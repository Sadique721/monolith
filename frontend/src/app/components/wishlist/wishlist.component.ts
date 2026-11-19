import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { WishlistService } from '../../services/wishlist.service';
import { CartService } from '../../services/cart.service';
import { WishlistItem } from '../../models/review.model';

@Component({
  selector: 'app-wishlist',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './wishlist.component.html',
  styleUrls: ['./wishlist.component.css']
})
export class WishlistComponent implements OnInit {
  wishlistService = inject(WishlistService);
  cartService = inject(CartService);

  items: WishlistItem[] = [];
  loading = true;
  toastMessage = '';
  Math = Math;

  // Search, Sort & Pagination
  searchQuery = '';
  sortBy: 'newest' | 'oldest' | 'price-low' | 'price-high' = 'newest';
  currentPage = 1;
  pageSize = 10;
  pageSizeOptions = [10, 25, 50, 100];

  fallbackSvg = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='300' height='300' viewBox='0 0 24 24' fill='none' stroke='%2394a3b8' stroke-width='1.5'%3E%3Crect x='3' y='3' width='18' height='18' rx='4' fill='%23f1f5f9'/%3E%3Cpath d='m21 15-5-5L5 21'/%3E%3Ccircle cx='8.5' cy='8.5' r='1.5' fill='%23cbd5e1'/%3E%3C/svg%3E";

  get filteredItems(): WishlistItem[] {
    let list = [...this.items];
    if (this.searchQuery.trim()) {
      const q = this.searchQuery.trim().toLowerCase();
      list = list.filter(i => 
        (i.productName || '').toLowerCase().includes(q) ||
        String(i.productId).includes(q)
      );
    }

    list.sort((a, b) => {
      if (this.sortBy === 'newest') {
        return (b.productId || 0) - (a.productId || 0);
      } else if (this.sortBy === 'oldest') {
        return (a.productId || 0) - (b.productId || 0);
      } else if (this.sortBy === 'price-low') {
        return (a.price || 0) - (b.price || 0);
      } else if (this.sortBy === 'price-high') {
        return (b.price || 0) - (a.price || 0);
      }
      return 0;
    });

    return list;
  }

  get paginatedItems(): WishlistItem[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredItems.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.ceil(this.filteredItems.length / this.pageSize) || 1;
  }

  onPageChange(page: number): void {
    if (page < 1 || page > this.totalPages) return;
    this.currentPage = page;
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  onPageSizeChange(size: number): void {
    this.pageSize = Number(size);
    this.currentPage = 1;
  }

  ngOnInit(): void {
    this.wishlistService.markWishlistAsViewed();
    this.loadWishlist();
  }

  loadWishlist(): void {
    this.loading = true;
    this.wishlistService.getWishlist().subscribe({
      next: (list) => {
        this.items = Array.isArray(list) ? list : (list as any)?.content || [];
        this.loading = false;
        this.wishlistService.markWishlistAsViewed();
      },
      error: () => {
        this.items = [];
        this.loading = false;
      }
    });
  }

  removeItem(item: WishlistItem): void {
    this.wishlistService.removeFromWishlist(item.productId).subscribe({
      next: () => {
        this.items = this.items.filter(i => i.productId !== item.productId);
        this.showToast(`Removed "${item.productName}" from wishlist`);
      },
      error: (err) => this.showToast(err.error?.message || 'Failed to remove item', true)
    });
  }

  moveToCart(item: WishlistItem): void {
    this.cartService.addToCart(item.productId, 1).subscribe({
      next: () => {
        this.removeItem(item);
        this.showToast(`Moved "${item.productName}" to shopping cart!`);
      },
      error: (err) => this.showToast(err.error?.message || 'Failed to move item to cart', true)
    });
  }

  moveAllToCart(): void {
    if (this.items.length === 0) return;
    const toMove = [...this.items];
    let count = 0;
    for (const item of toMove) {
      this.cartService.addToCart(item.productId, 1).subscribe({
        next: () => {
          count++;
          if (count === toMove.length) {
            this.wishlistService.clearWishlist().subscribe({
              next: () => {
                this.items = [];
                this.showToast(`Successfully moved ${count} items to your shopping cart!`);
              }
            });
          }
        }
      });
    }
  }

  clearWishlist(): void {
    if (!confirm('Are you sure you want to remove all saved items from your wishlist?')) return;
    this.wishlistService.clearWishlist().subscribe({
      next: () => {
        this.items = [];
        this.showToast('Wishlist cleared.');
      }
    });
  }

  onImgError(event: Event): void {
    const target = event.target as HTMLImageElement;
    if (target) {
      target.onerror = null;
      target.src = this.fallbackSvg;
    }
  }

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    setTimeout(() => this.toastMessage = '', 3000);
  }
}

