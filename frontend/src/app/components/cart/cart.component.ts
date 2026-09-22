import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { CartService } from '../../services/cart.service';
import { Cart, CartItem } from '../../models/cart.model';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './cart.component.html',
  styleUrls: ['./cart.component.css']
})
export class CartComponent implements OnInit {
  cartService = inject(CartService);
  router = inject(Router);

  cart: Cart | null = null;
  loading = true;
  toastMessage = '';
  selectedProductIds = new Set<number>();

  ngOnInit(): void {
    this.loadCart();
  }

  loadCart(): void {
    this.loading = true;
    this.cartService.getCart().subscribe({
      next: (res) => {
        this.cart = res;
        this.loading = false;
        // Default select all items on initial load
        if (this.cart?.items) {
          this.cart.items.forEach(i => this.selectedProductIds.add(i.productId));
        }
      },
      error: () => {
        this.loading = false;
        this.cart = null;
      }
    });
  }

  isItemSelected(productId: number): boolean {
    return this.selectedProductIds.has(productId);
  }

  toggleItemSelection(productId: number): void {
    if (this.selectedProductIds.has(productId)) {
      this.selectedProductIds.delete(productId);
    } else {
      this.selectedProductIds.add(productId);
    }
  }

  areAllSelected(): boolean {
    if (!this.cart?.items?.length) return false;
    return this.cart.items.every(i => this.selectedProductIds.has(i.productId));
  }

  toggleSelectAll(): void {
    if (!this.cart?.items?.length) return;
    if (this.areAllSelected()) {
      this.selectedProductIds.clear();
    } else {
      this.cart.items.forEach(i => this.selectedProductIds.add(i.productId));
    }
  }

  getSelectedCount(): number {
    return this.selectedProductIds.size;
  }

  getSelectedTotal(): number {
    if (!this.cart?.items) return 0;
    return this.cart.items
      .filter(i => this.selectedProductIds.has(i.productId))
      .reduce((sum, i) => sum + (i.totalPrice || i.subtotal || (i.price * i.quantity)), 0);
  }

  proceedToCheckout(): void {
    if (this.getSelectedCount() === 0) {
      this.showToast('Please select at least one item to proceed with checkout', true);
      return;
    }
    const ids = Array.from(this.selectedProductIds).join(',');
    this.router.navigate(['/checkout'], { queryParams: { selectedIds: ids } });
  }

  updateQty(item: CartItem, delta: number): void {
    const newQty = item.quantity + delta;
    if (newQty <= 0) {
      this.removeItem(item);
      return;
    }
    // Backend uses productId as identifier for cart operations
    this.cartService.updateQuantity(item.productId, newQty).subscribe({
      next: () => this.loadCart(), // refresh from server
      error: (err) => this.showToast(err.error?.message || 'Could not update quantity', true)
    });
  }

  removeItem(item: CartItem): void {
    // Backend removes by productId, not cartItemId
    this.cartService.removeItem(item.productId).subscribe({
      next: () => {
        this.loadCart();
        this.showToast(`Removed "${item.productName}" from cart`);
      },
      error: (err) => this.showToast(err.error?.message || 'Could not remove item', true)
    });
  }

  clearCart(): void {
    this.cartService.clearCart().subscribe({
      next: (updated) => {
        this.cart = updated;
        this.selectedProductIds.clear();
        this.showToast('Cart cleared');
      }
    });
  }

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    setTimeout(() => this.toastMessage = '', 3000);
  }

  onImgError(event: Event): void {
    const target = event.target as HTMLImageElement;
    if (target) {
      target.src = 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="80" height="80" viewBox="0 0 24 24" fill="none" stroke="%236366f1" stroke-width="1.5"><rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/></svg>';
    }
  }
}
