package com.example.demo.canteen;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/canteen")
public class CanteenController {

    private final CanteenService canteenService;
    private final CurrentUser currentUser;

    public CanteenController(CanteenService canteenService, CurrentUser currentUser) {
        this.canteenService = canteenService;
        this.currentUser = currentUser;
    }

    // --------------------------------------------------------------------- menu

    /** The menu is open to every signed-in account. */
    @GetMapping("/menu")
    public List<CanteenService.MenuItemView> menu() {
        return canteenService.menu();
    }

    @PostMapping("/menu")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CanteenItem> createItem(@RequestBody CanteenService.MenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(canteenService.createItem(request));
    }

    @PutMapping("/menu/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CanteenItem updateItem(@PathVariable Long id, @RequestBody CanteenService.MenuItemRequest request) {
        return canteenService.updateItem(id, request);
    }

    @DeleteMapping("/menu/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteItem(@PathVariable Long id) {
        canteenService.deleteItem(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------- orders

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<CanteenService.OrderView> orders() {
        return canteenService.listOrders();
    }

    @GetMapping("/orders/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<CanteenService.OrderView> myOrders() {
        return canteenService.myOrders(currentUser.require());
    }

    @PostMapping("/orders")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<CanteenService.OrderView> place(@RequestBody CanteenService.OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(canteenService.place(currentUser.require(), request));
    }

    @PatchMapping("/orders/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public CanteenService.OrderView setStatus(@PathVariable Long id, @RequestParam String status) {
        return canteenService.setStatus(id, status);
    }

    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','STUDENT')")
    public CanteenService.OrderView cancel(@PathVariable Long id) {
        return canteenService.cancel(currentUser.require(), id);
    }
}
