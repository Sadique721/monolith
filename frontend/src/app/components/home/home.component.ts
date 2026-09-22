import { Component, OnInit, OnDestroy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { ProductService } from '../../services/product.service';
import { CartService } from '../../services/cart.service';
import { WishlistService } from '../../services/wishlist.service';
import { Product, Category } from '../../models/product.model';
import { getCategoryMeta } from '../../utils/category-meta.util';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit, OnDestroy {
  productService = inject(ProductService);
  cartService = inject(CartService);
  wishlistService = inject(WishlistService);
  router = inject(Router);

  categories: Category[] = [];
  featuredProducts: Product[] = [];
  topDeals: Product[] = [];
  loading = true;
  errorMsg = '';
  toastMessage = '';

  heroBanners = [
    {
      title: 'Next-Gen Wireless Tech & Audio',
      subtitle: 'Up to 40% OFF on Noise Cancelling Headphones & Smart Accessories',
      image: '/images/banner_hero_electronics.jpg',
      link: '/products',
      catId: 1
    },
    {
      title: 'Modern Minimalist Lifestyle',
      subtitle: 'Redefine Your Space with Solid Walnut Organizers & Ambient Lighting',
      image: '/images/banner_smart_living.jpg',
      link: '/products',
      catId: 2
    },
    {
      title: 'Premium Apparel & Luxury Watches',
      subtitle: 'Handcrafted Timepieces & Designer Travel Backpacks',
      image: '/images/banner_fashion_lifestyle.jpg',
      link: '/products',
      catId: 3
    }
  ];

  activeSlide = 0;
  private slideTimer: any;

  ngOnInit(): void {
    this.loadData();
    this.slideTimer = setInterval(() => {
      this.activeSlide = (this.activeSlide + 1) % this.heroBanners.length;
    }, 6000);
  }

  ngOnDestroy(): void {
    if (this.slideTimer) {
      clearInterval(this.slideTimer);
    }
  }

  loadData(): void {
    this.loading = true;
    this.errorMsg = '';

    // Fetch categories directly from DB
    this.productService.getCategories().subscribe({
      next: (cats) => {
        this.categories = cats || [];
      },
      error: (err) => console.error('Error fetching categories', err)
    });

    // Fetch products directly from DB
    this.productService.getProducts({ page: 0, size: 8, sortBy: 'createdAt', sortDir: 'DESC' }).subscribe({
      next: (res) => {
        this.featuredProducts = res?.content || [];
        this.topDeals = [...(res?.content || [])].sort((a, b) => (b.discountPercent || 0) - (a.discountPercent || 0)).slice(0, 4);
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.errorMsg = 'Could not load products from server.';
      }
    });
  }

  addToCart(product: Product, event: Event): void {
    event.stopPropagation();
    this.cartService.addToCart(product.productId, 1, product.price, product.productName, product.mainImageURL).subscribe({
      next: () => this.showToast(`Added "${product.productName}" to cart!`),
      error: (err) => this.showToast(err.error?.message || 'Failed to add item to cart', true)
    });
  }

  toggleWishlist(product: Product, event: Event): void {
    event.stopPropagation();
    this.wishlistService.toggleWishlist(product.productId).subscribe({
      next: () => this.showToast(`Wishlist updated for "${product.productName}"`),
      error: () => this.showToast('Please sign in to save wishlist', true)
    });
  }

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    setTimeout(() => this.toastMessage = '', 3000);
  }

  getCategoryMeta = getCategoryMeta;
}
