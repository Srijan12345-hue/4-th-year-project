package com.example.demo.canteen;

import com.example.demo.academic.Student;
import com.example.demo.academic.StudentRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.ForbiddenException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Canteen menu and the orders that students place from it. */
@Service
public class CanteenService {

    private static final Set<String> CATEGORIES = Set.of("BREAKFAST", "LUNCH", "SNACKS", "BEVERAGE");
    private static final Set<String> STATUSES = Set.of("PLACED", "READY", "SERVED", "CANCELLED");

    private final CanteenItemRepository items;
    private final CanteenOrderRepository orders;
    private final StudentRepository students;

    public CanteenService(CanteenItemRepository items, CanteenOrderRepository orders, StudentRepository students) {
        this.items = items;
        this.orders = orders;
        this.students = students;
    }

    // --------------------------------------------------------------------- menu

    @Transactional(readOnly = true)
    public List<MenuItemView> menu() {
        return items.findAllByOrderByCategoryAscNameAsc().stream()
                .map(item -> new MenuItemView(item.getId(), item.getName(), item.getCategory(),
                        item.getPrice(), item.isAvailable()))
                .toList();
    }

    @Transactional
    public CanteenItem createItem(MenuItemRequest request) {
        validateItem(request, null);
        CanteenItem item = new CanteenItem();
        apply(item, request);
        return items.save(item);
    }

    @Transactional
    public CanteenItem updateItem(Long id, MenuItemRequest request) {
        CanteenItem item = getItem(id);
        validateItem(request, id);
        apply(item, request);
        return items.save(item);
    }

    @Transactional
    public void deleteItem(Long id) {
        items.delete(getItem(id));
    }

    private CanteenItem getItem(Long id) {
        return items.findById(id).orElseThrow(() -> new NotFoundException("Menu item " + id + " was not found"));
    }

    private void validateItem(MenuItemRequest request, Long existingId) {
        if (request == null || isBlank(request.name())) {
            throw new BadRequestException("An item name is required");
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("The price must be zero or more");
        }
        if (request.price().compareTo(new BigDecimal("100000")) > 0) {
            throw new BadRequestException("The price is too large");
        }
        items.findByNameIgnoreCase(request.name().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("An item named " + request.name() + " is already on the menu");
            }
        });
    }

    private void apply(CanteenItem item, MenuItemRequest request) {
        item.setName(request.name().trim());
        item.setCategory(category(request.category()));
        item.setPrice(request.price().setScale(2, RoundingMode.HALF_UP));
        item.setAvailable(request.available() == null || request.available());
    }

    private String category(String value) {
        if (isBlank(value)) {
            return "SNACKS";
        }
        String category = value.trim().toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(category)) {
            throw new BadRequestException("Choose Breakfast, Lunch, Snacks or Beverage as the category");
        }
        return category;
    }

    // ------------------------------------------------------------------- orders

    @Transactional(readOnly = true)
    public List<OrderView> listOrders() {
        Map<Long, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity()));
        return orders.findAllByOrderByOrderedAtDesc().stream()
                .map(order -> view(order, studentById.get(order.getStudentId())))
                .toList();
    }

    /** A student orders one menu item. The student pays at the counter. */
    @Transactional
    public OrderView place(User user, OrderRequest request) {
        if (request == null || request.itemId() == null) {
            throw new BadRequestException("Choose an item from the menu");
        }
        int quantity = request.quantity() == null ? 1 : request.quantity();
        if (quantity < 1 || quantity > 20) {
            throw new BadRequestException("The quantity must be between 1 and 20");
        }
        Student student = student(user);
        CanteenItem item = getItem(request.itemId());
        if (!item.isAvailable()) {
            throw new ConflictException(item.getName() + " is not available right now");
        }

        CanteenOrder order = new CanteenOrder();
        order.setStudentId(student.getId());
        order.setItemId(item.getId());
        order.setItemName(item.getName());
        order.setUnitPrice(item.getPrice());
        order.setQuantity(quantity);
        order.setStatus("PLACED");
        order.setOrderedAt(LocalDateTime.now());
        order.setUpdatedAt(order.getOrderedAt());
        return view(orders.save(order), student);
    }

    @Transactional(readOnly = true)
    public List<OrderView> myOrders(User user) {
        Student student = student(user);
        return orders.findByStudentIdOrderByOrderedAtDesc(student.getId()).stream()
                .map(order -> view(order, student))
                .toList();
    }

    /** The canteen moves an order to READY or SERVED, or cancels it. */
    @Transactional
    public OrderView setStatus(Long id, String status) {
        CanteenOrder order = getOrder(id);
        String next = isBlank(status) ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(next)) {
            throw new BadRequestException("Choose Placed, Ready, Served or Cancelled as the status");
        }
        if (order.getStatus().equals(next)) {
            return view(order, null);
        }
        if (!canMove(order.getStatus(), next)) {
            throw new ConflictException("An order that is " + label(order.getStatus()) + " cannot be " + label(next));
        }
        order.setStatus(next);
        order.setUpdatedAt(LocalDateTime.now());
        return view(orders.save(order), null);
    }

    /** A student cancels their own order while it is still placed or ready. */
    @Transactional
    public OrderView cancel(User user, Long id) {
        CanteenOrder order = getOrder(id);
        if (user.getRole() == Role.STUDENT) {
            Student student = student(user);
            if (!Objects.equals(order.getStudentId(), student.getId())) {
                throw new ForbiddenException("You can cancel only your own order");
            }
        }
        if (!canMove(order.getStatus(), "CANCELLED")) {
            throw new ConflictException("This order is already " + label(order.getStatus()));
        }
        order.setStatus("CANCELLED");
        order.setUpdatedAt(LocalDateTime.now());
        return view(orders.save(order), null);
    }

    private boolean canMove(String from, String to) {
        return switch (from) {
            case "PLACED" -> to.equals("READY") || to.equals("CANCELLED");
            case "READY" -> to.equals("SERVED") || to.equals("CANCELLED");
            default -> false;
        };
    }

    private CanteenOrder getOrder(Long id) {
        return orders.findById(id).orElseThrow(() -> new NotFoundException("Order " + id + " was not found"));
    }

    private Student student(User user) {
        return students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
    }

    private OrderView view(CanteenOrder order, Student student) {
        return new OrderView(
                order.getId(),
                order.getStudentId(),
                student == null ? "Unknown student" : student.getFullName(),
                student == null ? null : student.getRollNo(),
                order.getItemId(),
                order.getItemName(),
                order.getUnitPrice(),
                order.getQuantity(),
                order.total(),
                order.getStatus(),
                order.getOrderedAt(),
                order.getUpdatedAt());
    }

    private static String label(String status) {
        return switch (status) {
            case "PLACED" -> "placed";
            case "READY" -> "ready";
            case "SERVED" -> "served";
            default -> "cancelled";
        };
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // -------------------------------------------------------------------- views

    public record MenuItemView(Long id, String name, String category, BigDecimal price, boolean available) {

    }

    public record OrderView(Long id, Long studentId, String studentName, String rollNo, Long itemId,
                            String itemName, BigDecimal unitPrice, Integer quantity, BigDecimal total,
                            String status, LocalDateTime orderedAt, LocalDateTime updatedAt) {

    }

    public record MenuItemRequest(String name, String category, BigDecimal price, Boolean available) {

    }

    public record OrderRequest(Long itemId, Integer quantity) {

    }
}