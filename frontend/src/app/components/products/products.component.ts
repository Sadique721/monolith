import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, ActivatedRoute, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ProductService } from '../../services/product.service';
import { CartService } from '../../services/cart.service';
import { WishlistService } from '../../services/wishlist.service';
import { Product, Category, SubCategory } from '../../models/product.model';
import { getCategoryMeta } from '../../utils/category-meta.util';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './products.component.html',
  styleUrls: ['./products.component.css']
})
export class ProductsComponent implements OnInit {
  getCategoryMeta = getCategoryMeta;
  productService = inject(ProductService);
  cartService = inject(CartService);
  wishlistService = inject(WishlistService);
  route = inject(ActivatedRoute);
  router = inject(Router);

  products: Product[] = [];
  categories: Category[] = [];
  subCategories: SubCategory[] = [];
  
  loading = true;
  totalElements = 0;
  totalPages = 0;
  currentPage = 0;
  pageSize = 12;

  // Filters
  selectedCategoryId: number | null = null;
  selectedSubCategoryId: number | null = null;
  searchKeyword = '';
  minPrice: number | null = null;
  maxPrice: number | null = null;
  sortBy = 'createdAt';
  sortDir = 'DESC';

  toastMessage = '';

  get displayProducts(): Product[] {
    if (!this.searchKeyword || !this.searchKeyword.trim()) {
      return this.products;
    }
    const q = this.searchKeyword.trim().toLowerCase();
    return this.products.filter(p =>
      (p.productName && p.productName.toLowerCase().includes(q)) ||
      (p.brand && p.brand.toLowerCase().includes(q)) ||
      (p.description && p.description.toLowerCase().includes(q)) ||
      String(p.productId).includes(q)
    );
  }

  ngOnInit(): void {
    this.loadCategories();
    this.route.queryParams.subscribe(params => {
      if (params['keyword']) this.searchKeyword = params['keyword'];
      if (params['categoryId']) this.selectedCategoryId = +params['categoryId'];
      if (params['subCategoryId']) this.selectedSubCategoryId = +params['subCategoryId'];
      this.fetchProducts();
    });
  }

  loadCategories(): void {
    this.productService.getCategories().subscribe({
      next: (cats) => {
        this.categories = cats || [];
        this.updateSubcategories();
      }
    });
  }

  updateSubcategories(): void {
    if (this.selectedCategoryId) {
      const selected = this.categories.find(c => c.categoryId === this.selectedCategoryId);
      this.subCategories = selected?.subCategories || [];
    } else {
      this.subCategories = [];
    }
  }

  fetchProducts(page = 0): void {
    this.loading = true;
    this.currentPage = page;

    this.productService.getProducts({
      page: this.currentPage,
      size: this.pageSize,
      keyword: this.searchKeyword || undefined,
      categoryId: this.selectedCategoryId || undefined,
      subCategoryId: this.selectedSubCategoryId || undefined,
      minPrice: this.minPrice || undefined,
      maxPrice: this.maxPrice || undefined,
      sortBy: this.sortBy,
      sortDir: this.sortDir
    }).subscribe({
      next: (res) => {
        this.products = res?.content || [];
        this.totalPages = res?.totalPages || 0;
        this.totalElements = res?.totalElements || 0;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.products = [];
      }
    });
  }

  onCategorySelect(catId: number | null): void {
    this.selectedCategoryId = catId;
    this.selectedSubCategoryId = null;
    this.updateSubcategories();
    this.fetchProducts();
  }

  onSubCategorySelect(subId: number | null): void {
    this.selectedSubCategoryId = subId;
    this.fetchProducts();
  }

  onSortChange(event: any): void {
    const val = event.target.value;
    if (val === 'price-asc') {
      this.sortBy = 'price';
      this.sortDir = 'ASC';
    } else if (val === 'price-desc') {
      this.sortBy = 'price';
      this.sortDir = 'DESC';
    } else {
      this.sortBy = 'createdAt';
      this.sortDir = 'DESC';
    }
    this.fetchProducts();
  }

  clearFilters(): void {
    this.searchKeyword = '';
    this.selectedCategoryId = null;
    this.selectedSubCategoryId = null;
    this.minPrice = null;
    this.maxPrice = null;
    this.fetchProducts();
  }

  addToCart(product: Product, event: Event): void {
    event.stopPropagation();
    this.cartService.addToCart(product.productId, 1, product.price, product.productName, product.mainImageURL).subscribe({
      next: () => this.showToast(`Added "${product.productName}" to cart!`),
      error: () => this.showToast('Failed to add item to cart', true)
    });
  }

  toggleWishlist(product: Product, event: Event): void {
    event.stopPropagation();
    this.wishlistService.toggleWishlist(product.productId).subscribe({
      next: () => this.showToast(`Wishlist updated for "${product.productName}"`),
      error: () => this.showToast('Please sign in to manage wishlist', true)
    });
  }

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    setTimeout(() => this.toastMessage = '', 3000);
  }
}
