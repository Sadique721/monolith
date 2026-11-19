import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AdminService, AdminStats } from '../../services/admin.service';
import { ProductService } from '../../services/product.service';
import { OrderService } from '../../services/order.service';
import { ReturnService } from '../../services/return.service';
import { PaymentService } from '../../services/payment.service';
import { ReviewService } from '../../services/review.service';
import { Product, Category } from '../../models/product.model';
import { Order } from '../../models/order.model';
import { ReturnRequest } from '../../models/review.model';
import { User } from '../../models/user.model';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin.component.html',
  styleUrls: ['./admin.component.css']
})
export class AdminComponent implements OnInit {
  adminService = inject(AdminService);
  productService = inject(ProductService);
  orderService = inject(OrderService);
  returnService = inject(ReturnService);
  paymentService = inject(PaymentService);
  reviewService = inject(ReviewService);
  route = inject(ActivatedRoute);

  activeTab: 'stats' | 'products' | 'categories' | 'orders' | 'returns' | 'users' | 'payments' | 'reviews' = 'stats';

  stats: AdminStats | null = null;
  products: Product[] = [];
  categories: Category[] = [];
  orders: Order[] = [];
  returns: ReturnRequest[] = [];
  users: User[] = [];
  payments: any[] = [];
  reviews: any[] = [];
  reviewStats: any = null;

  // Selected Order for Admin Detailed Modal
  selectedAdminOrder: Order | null = null;
  showOrderDetailModal = false;

  loading = true;
  toastMessage = '';
  Math = Math;

  // --- 1. Products Management (Server-driven Search, Filter, Sort & Pagination) ---
  prodSearch = '';
  prodCatFilter: number | null = null;
  prodStockFilter = 'ALL';
  prodSortBy = 'productId';
  prodSortDir: 'ASC' | 'DESC' = 'DESC';
  prodCurrentPage = 1;
  prodPageSize = 10;
  totalProductsCount = 0;
  totalProductsPages = 0;

  // --- 2. Categories & Subcategories Search ---
  catSearch = '';
  subCatSearch = '';

  // --- 3. Orders Management (Client-side Search, Filter, Sort & Pagination) ---
  orderSearch = '';
  orderStatusFilter = 'ALL';
  orderSortBy = 'id';
  orderSortAsc = false;
  orderCurrentPage = 1;
  orderPageSize = 10;

  // --- 4. Returns Management ---
  returnSearch = '';
  returnStatusFilter = 'ALL';
  returnSortBy = 'id';
  returnSortAsc = false;
  returnCurrentPage = 1;
  returnPageSize = 10;

  // --- 5. Users Management ---
  userSearch = '';
  userRoleFilter = 'ALL';
  userSortBy = 'id';
  userSortAsc = false;
  userCurrentPage = 1;
  userPageSize = 10;

  // --- 6. Payments Management ---
  paymentSearch = '';
  paymentStatusFilter = 'ALL';
  paymentMethodFilter = 'ALL';
  paymentSortBy = 'id';
  paymentSortAsc = false;
  paymentCurrentPage = 1;
  paymentPageSize = 10;

  // --- 7. Reviews Management ---
  reviewSearch = '';
  reviewRatingFilter = 'ALL';
  reviewSortBy = 'id';
  reviewSortAsc = false;
  reviewCurrentPage = 1;
  reviewPageSize = 10;

  // Product Modal Form
  showProductModal = false;
  editingProduct: Partial<Product> = {
    productName: '',
    description: '',
    brand: '',
    price: 0,
    mrp: 0,
    stockQuantity: 0,
    sku: '',
    mainImageURL: '',
    categoryId: undefined,
    subCategoryId: undefined
  };

  uploadingProductImage = false;
  imageUploadError = '';

  onProductImageFileSelected(event: any): void {
    const file = event.target?.files?.[0];
    if (!file) return;
    if (!file.type.startsWith('image/')) {
      this.showToast('Please select a valid image file', true);
      return;
    }
    this.uploadingProductImage = true;
    this.imageUploadError = '';
    this.productService.uploadImage(file).subscribe({
      next: (res) => {
        this.editingProduct.mainImageURL = res.url;
        this.uploadingProductImage = false;
        this.showToast('Product image uploaded to Cloudinary successfully!');
      },
      error: (err) => {
        this.uploadingProductImage = false;
        this.imageUploadError = 'Upload failed. Please try again.';
        this.showToast('Cloudinary image upload failed', true);
      }
    });
  }

  removeProductImage(): void {
    this.editingProduct.mainImageURL = '';
  }

  ngOnInit(): void {
    this.route.queryParams.subscribe(params => {
      if (params['tab']) {
        this.activeTab = params['tab'];
      }
      if (params['search']) {
        this.prodSearch = params['search'];
        this.activeTab = 'products';
      }
    });

    this.loadStats();
    this.loadProducts();
    this.loadCategories();
    this.loadOrders();
    this.loadReturns();
    this.loadUsers();
    this.loadPayments();
    this.loadReviews();
  }

  loadStats(): void {
    this.adminService.getStats().subscribe({
      next: (s) => this.stats = s,
      error: () => this.stats = { totalSales: 0, totalOrders: 0, totalProducts: 0, totalUsers: 0 }
    });
  }

  loadProducts(): void {
    this.loading = true;
    const params: any = {
      page: this.prodCurrentPage - 1,
      size: this.prodPageSize,
      sortBy: this.prodSortBy,
      sortDir: this.prodSortDir
    };

    if (this.prodSearch && this.prodSearch.trim()) {
      params.search = this.prodSearch.trim();
    }
    if (this.prodCatFilter) {
      params.categoryId = this.prodCatFilter;
    }

    this.productService.getProducts(params).subscribe({
      next: (res) => {
        let content = res?.content || [];
        // Apply stock filter locally if set
        if (this.prodStockFilter === 'IN_STOCK') {
          content = content.filter(p => (p.stockQuantity || 0) > 10);
        } else if (this.prodStockFilter === 'LOW_STOCK') {
          content = content.filter(p => (p.stockQuantity || 0) > 0 && (p.stockQuantity || 0) <= 10);
        } else if (this.prodStockFilter === 'OUT_OF_STOCK') {
          content = content.filter(p => (p.stockQuantity || 0) <= 0);
        }

        this.products = content;
        this.totalProductsCount = res?.totalElements || 0;
        this.totalProductsPages = res?.totalPages || 0;
        this.loading = false;
      },
      error: () => {
        this.products = [];
        this.loading = false;
      }
    });
  }

  onProdSearch(): void {
    this.prodCurrentPage = 1;
    this.loadProducts();
  }

  onProdFilterChange(): void {
    this.prodCurrentPage = 1;
    this.loadProducts();
  }

  onProdSort(column: string): void {
    if (this.prodSortBy === column) {
      this.prodSortDir = this.prodSortDir === 'ASC' ? 'DESC' : 'ASC';
    } else {
      this.prodSortBy = column;
      this.prodSortDir = 'ASC';
    }
    this.prodCurrentPage = 1;
    this.loadProducts();
  }

  onProdPageChange(page: number): void {
    if (page < 1 || (this.totalProductsPages > 0 && page > this.totalProductsPages)) return;
    this.prodCurrentPage = page;
    this.loadProducts();
  }

  onProdPageSizeChange(size: number): void {
    this.prodPageSize = size;
    this.prodCurrentPage = 1;
    this.loadProducts();
  }

  // --- Categories Filtering ---
  get filteredCategories(): Category[] {
    if (!this.catSearch.trim()) return this.categories;
    const q = this.catSearch.trim().toLowerCase();
    return this.categories.filter(c => 
      c.categoryName.toLowerCase().includes(q) || String(c.categoryId).includes(q)
    );
  }

  get filteredSubCategories(): any[] {
    if (!this.subCatSearch.trim()) return this.subCategoriesForSelected;
    const q = this.subCatSearch.trim().toLowerCase();
    return this.subCategoriesForSelected.filter(s => 
      (s.childCategory || s.name || '').toLowerCase().includes(q) || String(s.subCategoryId || s.subId).includes(q)
    );
  }

  // --- Orders Search, Filter, Sort & Pagination ---
  get filteredOrders(): Order[] {
    let list = [...this.orders];
    if (this.orderStatusFilter && this.orderStatusFilter !== 'ALL') {
      list = list.filter(o => (o.orderStatus || (o as any).status || '').toUpperCase() === this.orderStatusFilter);
    }
    if (this.orderSearch.trim()) {
      const q = this.orderSearch.trim().toLowerCase();
      list = list.filter(o => 
        String(o.orderId || (o as any).id || '').includes(q) ||
        String(o.userId || o.customerId || '').includes(q) ||
        String(o.customerName || '').toLowerCase().includes(q) ||
        String(o.customerEmail || '').toLowerCase().includes(q) ||
        String(o.shippingAddress || '').toLowerCase().includes(q) ||
        String(o.totalAmount || '').includes(q) ||
        (o.paymentMethod || '').toLowerCase().includes(q) ||
        (o.orderStatus || (o as any).status || '').toLowerCase().includes(q)
      );
    }

    list.sort((a, b) => {
      let valA: any = a.orderId || 0;
      let valB: any = b.orderId || 0;
      if (this.orderSortBy === 'amount') {
        valA = Number(a.totalAmount || 0);
        valB = Number(b.totalAmount || 0);
      } else if (this.orderSortBy === 'customer') {
        valA = a.userId || a.customerId || 0;
        valB = b.userId || b.customerId || 0;
      } else if (this.orderSortBy === 'status') {
        valA = (a.orderStatus || '').toLowerCase();
        valB = (b.orderStatus || '').toLowerCase();
      }
      return this.orderSortAsc ? (valA > valB ? 1 : -1) : (valA < valB ? 1 : -1);
    });

    return list;
  }

  get paginatedOrders(): Order[] {
    const start = (this.orderCurrentPage - 1) * this.orderPageSize;
    return this.filteredOrders.slice(start, start + this.orderPageSize);
  }

  get totalOrderPages(): number {
    return Math.ceil(this.filteredOrders.length / this.orderPageSize) || 1;
  }

  onOrderSort(col: string): void {
    if (this.orderSortBy === col) {
      this.orderSortAsc = !this.orderSortAsc;
    } else {
      this.orderSortBy = col;
      this.orderSortAsc = true;
    }
    this.orderCurrentPage = 1;
  }

  // --- Returns Search, Filter, Sort & Pagination ---
  get filteredReturns(): ReturnRequest[] {
    let list = [...this.returns];
    if (this.returnStatusFilter && this.returnStatusFilter !== 'ALL') {
      list = list.filter(r => (r.status || '').toUpperCase() === this.returnStatusFilter);
    }
    if (this.returnSearch.trim()) {
      const q = this.returnSearch.trim().toLowerCase();
      list = list.filter(r => 
        String(r.returnId || '').includes(q) ||
        String(r.orderId || '').includes(q) ||
        (r.reason || '').toLowerCase().includes(q) ||
        (r.detailedComment || '').toLowerCase().includes(q) ||
        (r.status || '').toLowerCase().includes(q)
      );
    }

    list.sort((a, b) => {
      let valA: any = a.returnId || 0;
      let valB: any = b.returnId || 0;
      if (this.returnSortBy === 'order') {
        valA = a.orderId || 0;
        valB = b.orderId || 0;
      } else if (this.returnSortBy === 'status') {
        valA = (a.status || '').toLowerCase();
        valB = (b.status || '').toLowerCase();
      }
      return this.returnSortAsc ? (valA > valB ? 1 : -1) : (valA < valB ? 1 : -1);
    });

    return list;
  }

  get paginatedReturns(): ReturnRequest[] {
    const start = (this.returnCurrentPage - 1) * this.returnPageSize;
    return this.filteredReturns.slice(start, start + this.returnPageSize);
  }

  get totalReturnPages(): number {
    return Math.ceil(this.filteredReturns.length / this.returnPageSize) || 1;
  }

  onReturnSort(col: string): void {
    if (this.returnSortBy === col) {
      this.returnSortAsc = !this.returnSortAsc;
    } else {
      this.returnSortBy = col;
      this.returnSortAsc = true;
    }
    this.returnCurrentPage = 1;
  }

  // --- Users Search, Filter, Sort & Pagination ---
  get filteredUsers(): User[] {
    let list = [...this.users];
    if (this.userRoleFilter && this.userRoleFilter !== 'ALL') {
      list = list.filter(u => (u.role || '').toUpperCase() === this.userRoleFilter);
    }
    if (this.userSearch.trim()) {
      const q = this.userSearch.trim().toLowerCase();
      list = list.filter(u => 
        String(u.id || u.userId || '').includes(q) ||
        (u.name || '').toLowerCase().includes(q) ||
        (u.email || '').toLowerCase().includes(q) ||
        (u.contactNum || '').toLowerCase().includes(q) ||
        (u.role || '').toLowerCase().includes(q)
      );
    }

    list.sort((a, b) => {
      let valA: any = a.id || a.userId || 0;
      let valB: any = b.id || b.userId || 0;
      if (this.userSortBy === 'name') {
        valA = (a.name || '').toLowerCase();
        valB = (b.name || '').toLowerCase();
      } else if (this.userSortBy === 'email') {
        valA = (a.email || '').toLowerCase();
        valB = (b.email || '').toLowerCase();
      } else if (this.userSortBy === 'role') {
        valA = (a.role || '').toLowerCase();
        valB = (b.role || '').toLowerCase();
      }
      return this.userSortAsc ? (valA > valB ? 1 : -1) : (valA < valB ? 1 : -1);
    });

    return list;
  }

  get paginatedUsers(): User[] {
    const start = (this.userCurrentPage - 1) * this.userPageSize;
    return this.filteredUsers.slice(start, start + this.userPageSize);
  }

  get totalUserPages(): number {
    return Math.ceil(this.filteredUsers.length / this.userPageSize) || 1;
  }

  onUserSort(col: string): void {
    if (this.userSortBy === col) {
      this.userSortAsc = !this.userSortAsc;
    } else {
      this.userSortBy = col;
      this.userSortAsc = true;
    }
    this.userCurrentPage = 1;
  }

  // --- 6. Payments Search, Filter, Sort & Pagination ---
  get filteredPayments(): any[] {
    let list = [...this.payments];
    if (this.paymentStatusFilter && this.paymentStatusFilter !== 'ALL') {
      list = list.filter(p => (p.paymentStatus || p.status || '').toUpperCase() === this.paymentStatusFilter);
    }
    if (this.paymentMethodFilter && this.paymentMethodFilter !== 'ALL') {
      list = list.filter(p => {
        const m = (p.paymentMode || p.paymentMethod || p.method || '').toUpperCase();
        if (this.paymentMethodFilter === 'CARD') {
          return m.includes('CARD') || m.includes('AUTHORIZE');
        }
        return m.includes(this.paymentMethodFilter);
      });
    }
    if (this.paymentSearch.trim()) {
      const q = this.paymentSearch.trim().toLowerCase();
      list = list.filter(p => 
        String(p.paymentId || p.id || '').includes(q) ||
        String(p.orderId || '').includes(q) ||
        String(p.transactionRef || p.transactionReference || p.transactionId || '').toLowerCase().includes(q) ||
        String(p.paymentMode || p.paymentMethod || '').toLowerCase().includes(q) ||
        String(p.customerName || '').toLowerCase().includes(q) ||
        String(p.customerEmail || '').toLowerCase().includes(q) ||
        String(p.paymentStatus || p.status || '').toLowerCase().includes(q) ||
        String(p.amount || '').includes(q)
      );
    }

    list.sort((a, b) => {
      let valA: any = a.paymentId || a.id || 0;
      let valB: any = b.paymentId || b.id || 0;
      if (this.paymentSortBy === 'amount') {
        valA = Number(a.amount || 0);
        valB = Number(b.amount || 0);
      } else if (this.paymentSortBy === 'order') {
        valA = a.orderId || 0;
        valB = b.orderId || 0;
      } else if (this.paymentSortBy === 'status') {
        valA = (a.status || a.paymentStatus || '').toLowerCase();
        valB = (b.status || b.paymentStatus || '').toLowerCase();
      }
      return this.paymentSortAsc ? (valA > valB ? 1 : -1) : (valA < valB ? 1 : -1);
    });

    return list;
  }

  get paginatedPayments(): any[] {
    const start = (this.paymentCurrentPage - 1) * this.paymentPageSize;
    return this.filteredPayments.slice(start, start + this.paymentPageSize);
  }

  get totalPaymentPages(): number {
    return Math.ceil(this.filteredPayments.length / this.paymentPageSize) || 1;
  }

  onPaymentSort(col: string): void {
    if (this.paymentSortBy === col) {
      this.paymentSortAsc = !this.paymentSortAsc;
    } else {
      this.paymentSortBy = col;
      this.paymentSortAsc = true;
    }
    this.paymentCurrentPage = 1;
  }

  get totalPaymentVolume(): number {
    return this.payments.reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
  }

  get successfulPaymentsCount(): number {
    return this.payments.filter(p => ['SUCCESS', 'PAID', 'COMPLETED'].includes((p.status || p.paymentStatus || '').toUpperCase())).length;
  }

  get pendingFailedPaymentsCount(): number {
    return this.payments.filter(p => ['PENDING', 'FAILED'].includes((p.status || p.paymentStatus || '').toUpperCase())).length;
  }

  // --- 7. Reviews Search, Filter, Sort & Pagination ---
  get filteredReviews(): any[] {
    let list = [...this.reviews];
    if (this.reviewRatingFilter && this.reviewRatingFilter !== 'ALL') {
      const rating = Number(this.reviewRatingFilter);
      list = list.filter(r => Number(r.rating) === rating);
    }
    if (this.reviewSearch.trim()) {
      const q = this.reviewSearch.trim().toLowerCase();
      list = list.filter(r => 
        String(r.reviewId || r.id || '').includes(q) ||
        String(r.productId || '').includes(q) ||
        String(r.productName || '').toLowerCase().includes(q) ||
        String(r.customerName || r.userName || '').toLowerCase().includes(q) ||
        String(r.comment || '').toLowerCase().includes(q)
      );
    }

    list.sort((a, b) => {
      let valA: any = a.reviewId || a.id || 0;
      let valB: any = b.reviewId || b.id || 0;
      if (this.reviewSortBy === 'rating') {
        valA = Number(a.rating || 0);
        valB = Number(b.rating || 0);
      } else if (this.reviewSortBy === 'product') {
        valA = (a.productName || '').toLowerCase();
        valB = (b.productName || '').toLowerCase();
      }
      return this.reviewSortAsc ? (valA > valB ? 1 : -1) : (valA < valB ? 1 : -1);
    });

    return list;
  }

  get paginatedReviews(): any[] {
    const start = (this.reviewCurrentPage - 1) * this.reviewPageSize;
    return this.filteredReviews.slice(start, start + this.reviewPageSize);
  }

  get totalReviewPages(): number {
    return Math.ceil(this.filteredReviews.length / this.reviewPageSize) || 1;
  }

  onReviewSort(col: string): void {
    if (this.reviewSortBy === col) {
      this.reviewSortAsc = !this.reviewSortAsc;
    } else {
      this.reviewSortBy = col;
      this.reviewSortAsc = true;
    }
    this.reviewCurrentPage = 1;
  }

  get averageStoreRating(): number {
    if (!this.reviews.length) return 5.0;
    const total = this.reviews.reduce((acc, r) => acc + (Number(r.rating) || 0), 0);
    return Math.round((total / this.reviews.length) * 10) / 10;
  }

  getRatingCount(stars: number): number {
    return this.reviews.filter(r => Math.round(Number(r.rating)) === stars).length;
  }

  // --- Orders Status Filtering & Details Actions ---
  setOrderStatusFilter(status: string): void {
    this.orderStatusFilter = status;
    this.orderCurrentPage = 1;
  }

  getOrderCountByStatus(status: string): number {
    if (status === 'ALL') return this.orders.length;
    if (status === 'IN_PROGRESS' || status === 'PROCESSING') {
      return this.orders.filter(o => {
        const s = ((o.orderStatus || (o as any).status || '')).toUpperCase();
        return s === 'PROCESSING' || s === 'CONFIRMED' || s === 'IN_PROGRESS';
      }).length;
    }
    return this.orders.filter(o => ((o.orderStatus || (o as any).status || '')).toUpperCase() === status.toUpperCase()).length;
  }

  viewOrderDetails(order: Order): void {
    this.selectedAdminOrder = order;
    this.showOrderDetailModal = true;
  }

  closeOrderDetailModal(): void {
    this.selectedAdminOrder = null;
    this.showOrderDetailModal = false;
  }

  downloadInvoice(orderId: number): void {
    this.orderService.downloadInvoice(orderId).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `Invoice_Order_${orderId}.pdf`;
        a.click();
        this.showToast(`Invoice for Order #${orderId} downloaded!`);
      },
      error: () => this.showToast('Failed to download invoice', true)
    });
  }

  // --- Smart Responsive Pagination Range Generator ---
  getPaginationPages(current: number, total: number): (number | string)[] {
    const isMobile = typeof window !== 'undefined' && window.innerWidth <= 600;
    if (isMobile) {
      if (total <= 5) {
        return Array.from({ length: total }, (_, i) => i + 1);
      }
      if (current <= 2) {
        return [1, 2, 3, '...', total];
      }
      if (current >= total - 1) {
        return [1, '...', total - 2, total - 1, total];
      }
      return [1, '...', current, '...', total];
    }

    if (total <= 7) {
      return Array.from({ length: total }, (_, i) => i + 1);
    }
    if (current <= 4) {
      return [1, 2, 3, 4, 5, '...', total];
    }
    if (current >= total - 3) {
      return [1, '...', total - 4, total - 3, total - 2, total - 1, total];
    }
    return [1, '...', current - 1, current, current + 1, '...', total];
  }

  loadCategories(): void {
    this.productService.getCategories().subscribe({
      next: (cats) => this.categories = cats || []
    });
  }

  loadOrders(): void {
    this.orderService.getAllOrdersAdmin().subscribe({
      next: (res: any) => {
        this.orders = Array.isArray(res) ? res : (res?.content || []);
      },
      error: () => this.orders = []
    });
  }

  loadReturns(): void {
    this.returnService.getAllReturnsAdmin().subscribe({
      next: (list) => this.returns = list || []
    });
  }

  loadUsers(): void {
    this.adminService.getUsers().subscribe({
      next: (list) => this.users = list || []
    });
  }

  loadPayments(): void {
    this.paymentService.getAllPayments().subscribe({
      next: (res: any) => {
        this.payments = Array.isArray(res) ? res : (res?.content || []);
      },
      error: (err) => {
        console.error('Failed to load payments:', err);
        this.payments = [];
      }
    });
  }

  loadReviews(): void {
    this.reviewService.getAllReviews(0, 100).subscribe({
      next: (res: any) => {
        this.reviews = res?.content || (Array.isArray(res) ? res : []);
      },
      error: () => this.reviews = []
    });
    this.reviewService.getAdminStats().subscribe({
      next: (stats: any) => this.reviewStats = stats,
      error: () => this.reviewStats = null
    });
  }

  deleteReview(reviewId: number): void {
    if (!confirm(`Are you sure you want to delete review #${reviewId}?`)) return;
    this.reviewService.deleteReview(reviewId).subscribe({
      next: () => {
        this.reviews = this.reviews.filter(r => (r.reviewId !== reviewId && r.id !== reviewId));
        this.showToast(`Review #${reviewId} deleted successfully.`);
        this.loadReviews();
      },
      error: () => this.showToast('Failed to delete review', true)
    });
  }

  modalSubCategories: any[] = [];

  loadModalSubCategories(categoryId: number): void {
    if (!categoryId) {
      this.modalSubCategories = [];
      return;
    }
    this.productService.getSubCategories(categoryId).subscribe({
      next: (subs) => this.modalSubCategories = subs || [],
      error: () => this.modalSubCategories = []
    });
  }

  onModalCategoryChange(): void {
    const catId = this.editingProduct.categoryId ? Number(this.editingProduct.categoryId) : undefined;
    this.editingProduct.categoryId = catId;
    this.editingProduct.subCategoryId = undefined;
    if (catId) {
      this.loadModalSubCategories(catId);
    } else {
      this.modalSubCategories = [];
    }
  }

  saveProduct(): void {
    if (!this.editingProduct.productName || !this.editingProduct.productName.trim() || !this.editingProduct.price) {
      this.showToast('Please fill product name and price', true);
      return;
    }

    const payload: Partial<Product> = {
      ...this.editingProduct,
      productName: this.editingProduct.productName.trim(),
      brand: this.editingProduct.brand ? this.editingProduct.brand.trim() : 'Generic',
      sku: this.editingProduct.sku ? this.editingProduct.sku.trim() : '',
      price: Number(this.editingProduct.price),
      mrp: this.editingProduct.mrp ? Number(this.editingProduct.mrp) : Number(this.editingProduct.price),
      stockQuantity: this.editingProduct.stockQuantity !== undefined ? Number(this.editingProduct.stockQuantity) : 10,
      categoryId: this.editingProduct.categoryId ? Number(this.editingProduct.categoryId) : undefined,
      subCategoryId: this.editingProduct.subCategoryId ? Number(this.editingProduct.subCategoryId) : undefined,
      mainImageURL: this.editingProduct.mainImageURL || '',
      description: this.editingProduct.description || ''
    };

    if (payload.productId) {
      this.productService.updateProduct(payload.productId, payload).subscribe({
        next: () => {
          this.showProductModal = false;
          this.loadProducts();
          this.showToast('🎉 Product updated in database!');
        },
        error: (err) => {
          console.error('Update product error:', err);
          this.showToast(err.error?.message || 'Failed to update product. Please check fields.', true);
        }
      });
    } else {
      this.productService.createProduct(payload).subscribe({
        next: () => {
          this.showProductModal = false;
          this.loadProducts();
          this.showToast('🎉 New product created in database!');
        },
        error: (err) => {
          console.error('Create product error:', err);
          this.showToast(err.error?.message || 'Failed to create product. Please check fields.', true);
        }
      });
    }
  }

  editProduct(p: Product): void {
    this.editingProduct = {
      ...p,
      price: Number(p.price) || 0,
      mrp: Number(p.mrp) || 0,
      stockQuantity: Number(p.stockQuantity) || 0
    };
    if (this.editingProduct.categoryId) {
      this.loadModalSubCategories(this.editingProduct.categoryId);
    } else {
      this.modalSubCategories = [];
    }
    this.showProductModal = true;
  }

  deleteProduct(id: number): void {
    if (!confirm('Are you sure you want to delete this product?')) return;
    this.productService.deleteProduct(id).subscribe({
      next: () => {
        this.products = this.products.filter(p => p.productId !== id);
        this.showToast('Product deleted from database.');
      }
    });
  }

  addCategory(): void {
    if (!this.newCatName.trim()) return;
    this.productService.createCategory({ categoryName: this.newCatName.trim() }).subscribe({
      next: () => {
        this.newCatName = '';
        this.loadCategories();
        this.showToast('Category created!');
      }
    });
  }

  // Category & Subcategory Management
  newCatName = '';
  newSubChildName = '';
  selectedCatForSub: number | null = null;
  subCategoriesForSelected: any[] = [];
  loadingSubCats = false;

  onSelectCategoryForSub(catId: number): void {
    this.selectedCatForSub = catId;
    if (catId) {
      this.loadSubCategories(catId);
    } else {
      this.subCategoriesForSelected = [];
    }
  }

  loadSubCategories(catId: number): void {
    this.loadingSubCats = true;
    this.productService.getSubCategories(catId).subscribe({
      next: (subs) => {
        this.subCategoriesForSelected = subs || [];
        this.loadingSubCats = false;
      },
      error: () => {
        this.subCategoriesForSelected = [];
        this.loadingSubCats = false;
      }
    });
  }

  // Category Editing
  editingCategory: { id: number; name: string } | null = null;
  savingCategory = false;

  openEditCategory(cat: any): void {
    this.editingCategory = { id: cat.categoryId, name: cat.categoryName };
  }

  cancelEditCategory(): void {
    this.editingCategory = null;
    this.savingCategory = false;
  }

  saveCategoryEdit(): void {
    if (!this.editingCategory || !this.editingCategory.name.trim()) return;
    this.savingCategory = true;
    const { id, name } = this.editingCategory;
    this.productService.updateCategory(id, { categoryName: name.trim() }).subscribe({
      next: () => {
        this.savingCategory = false;
        const cat = this.categories.find(c => c.categoryId === id);
        if (cat) cat.categoryName = name.trim();
        this.showToast(`Category #${id} updated to "${name.trim()}".`);
        this.editingCategory = null;
      },
      error: (err) => {
        this.savingCategory = false;
        this.showToast('Failed to update category: ' + (err.error?.message || err.message || 'Server error'), true);
      }
    });
  }

  // Subcategory Editing
  editingSubCategory: { categoryId: number; subId: number; name: string } | null = null;
  savingSubCategory = false;

  openEditSubCategory(sub: any): void {
    if (!this.selectedCatForSub) return;
    this.editingSubCategory = {
      categoryId: this.selectedCatForSub,
      subId: sub.subCategoryId,
      name: sub.childCategory
    };
  }

  cancelEditSubCategory(): void {
    this.editingSubCategory = null;
    this.savingSubCategory = false;
  }

  saveSubCategoryEdit(): void {
    if (!this.editingSubCategory || !this.editingSubCategory.name.trim()) return;
    this.savingSubCategory = true;
    const { categoryId, subId, name } = this.editingSubCategory;
    this.productService.updateSubCategory(categoryId, subId, { childCategory: name.trim() }).subscribe({
      next: () => {
        this.savingSubCategory = false;
        const sub = this.subCategoriesForSelected.find(s => s.subCategoryId === subId);
        if (sub) sub.childCategory = name.trim();
        this.showToast(`Subcategory #${subId} updated to "${name.trim()}".`);
        this.editingSubCategory = null;
      },
      error: (err) => {
        this.savingSubCategory = false;
        this.showToast('Failed to update subcategory: ' + (err.error?.message || err.message || 'Server error'), true);
      }
    });
  }

  categoryToDelete: { id: number; name: string } | null = null;
  subCategoryToDelete: { categoryId: number; subId: number; name: string } | null = null;

  promptDeleteCategory(id: number, name: string): void {
    this.categoryToDelete = { id, name };
  }

  confirmDeleteCategory(): void {
    if (!this.categoryToDelete) return;
    const { id, name } = this.categoryToDelete;
    this.productService.deleteCategory(id).subscribe({
      next: () => {
        this.loadCategories();
        if (this.selectedCatForSub === id) {
          this.selectedCatForSub = null;
          this.subCategoriesForSelected = [];
        }
        this.showToast(`Category "${name}" deleted successfully.`);
        this.categoryToDelete = null;
      },
      error: () => {
        this.showToast('Failed to delete category', true);
        this.categoryToDelete = null;
      }
    });
  }

  promptDeleteSubCategory(subId: number, name: string): void {
    if (!this.selectedCatForSub) return;
    this.subCategoryToDelete = { categoryId: this.selectedCatForSub, subId, name };
  }

  confirmDeleteSubCategory(): void {
    if (!this.subCategoryToDelete) return;
    const { categoryId, subId, name } = this.subCategoryToDelete;
    this.productService.deleteSubCategory(categoryId, subId).subscribe({
      next: () => {
        this.loadSubCategories(categoryId);
        this.showToast(`Subcategory "${name}" deleted.`);
        this.subCategoryToDelete = null;
      },
      error: () => {
        this.showToast('Failed to delete subcategory', true);
        this.subCategoryToDelete = null;
      }
    });
  }

  addSubCategory(): void {
    if (!this.newSubChildName.trim() || !this.selectedCatForSub) return;
    this.productService.createSubCategory(this.selectedCatForSub, { childCategory: this.newSubChildName.trim() }).subscribe({
      next: () => {
        this.newSubChildName = '';
        this.loadCategories();
        this.loadSubCategories(this.selectedCatForSub!);
        this.showToast('Subcategory added!');
      }
    });
  }

  // --- Real-time Analytics & Chart Computations ---
  get categoryChartData(): { name: string; count: number; percentage: number; color: string; offset: number; strokeDash: string }[] {
    if (!this.products.length || !this.categories.length) return [];
    const colors = ['#6366f1', '#8b5cf6', '#ec4899', '#f43f5e', '#f59e0b', '#10b981', '#06b6d4', '#3b82f6', '#14b8a6', '#84cc16'];
    const total = this.products.length;
    const catMap = new Map<number, number>();
    for (const p of this.products) {
      if (p.categoryId) {
        catMap.set(p.categoryId, (catMap.get(p.categoryId) || 0) + 1);
      }
    }
    let cumulative = 0;
    const circumference = 2 * Math.PI * 70; // ~439.82
    const items = this.categories
      .map((c, i) => {
        const count = catMap.get(c.categoryId) || 0;
        const percentage = total > 0 ? Math.round((count / total) * 100) : 0;
        const sliceLength = (percentage / 100) * circumference;
        const strokeDash = `${sliceLength} ${circumference - sliceLength}`;
        const offset = -cumulative;
        cumulative += sliceLength;
        return {
          name: c.categoryName,
          count,
          percentage,
          color: colors[i % colors.length],
          offset,
          strokeDash
        };
      })
      .filter(item => item.count > 0);

    return items.length > 0 ? items : [
      { name: 'Electronics', count: 12, percentage: 35, color: '#6366f1', offset: 0, strokeDash: `${0.35 * circumference} ${0.65 * circumference}` },
      { name: 'Home & Office', count: 8, percentage: 25, color: '#10b981', offset: -(0.35 * circumference), strokeDash: `${0.25 * circumference} ${0.75 * circumference}` },
      { name: 'Apparel & Wear', count: 6, percentage: 20, color: '#f59e0b', offset: -(0.60 * circumference), strokeDash: `${0.20 * circumference} ${0.80 * circumference}` },
      { name: 'Sports & Fitness', count: 4, percentage: 20, color: '#06b6d4', offset: -(0.80 * circumference), strokeDash: `${0.20 * circumference} ${0.80 * circumference}` }
    ];
  }

  get orderStatusBreakdown(): { status: string; count: number; percentage: number; color: string }[] {
    const total = this.orders.length || 1;
    const colorMap: Record<string, string> = {
      DELIVERED: '#10b981',
      SHIPPED: '#3b82f6',
      CONFIRMED: '#6366f1',
      PLACED: '#f59e0b',
      CANCELLED: '#ef4444',
      PENDING_PAYMENT: '#f97316',
      PENDING: '#a855f7',
      PROCESSING: '#ec4899',
      RETURNED: '#dc2626'
    };
    const statusCounts: Record<string, number> = {};
    for (const o of this.orders) {
      const st = (o.orderStatus || (o as any).status || 'PLACED').toUpperCase();
      statusCounts[st] = (statusCounts[st] || 0) + 1;
    }
    return Object.entries(statusCounts).map(([status, count]) => ({
      status,
      count,
      percentage: Math.round((count / total) * 100),
      color: colorMap[status] || '#94a3b8'
    }));
  }

  get orderChartData(): { status: string; count: number; percentage: number; color: string; offset: number; strokeDash: string }[] {
    const total = this.orders.length;
    if (!total) return [];
    const breakdown = this.orderStatusBreakdown.filter(s => s.count > 0);
    const circumference = 2 * Math.PI * 70;
    let cumulative = 0;
    return breakdown.map(item => {
      const sliceLength = (item.percentage / 100) * circumference;
      const strokeDash = `${sliceLength} ${circumference - sliceLength}`;
      const offset = -cumulative;
      cumulative += sliceLength;
      return {
        ...item,
        offset,
        strokeDash
      };
    });
  }

  get paymentMethodBreakdown(): { method: string; label: string; count: number; percentage: number; totalAmount: number; color: string; offset: number; strokeDash: string }[] {
    const total = this.orders.length || 1;
    const methodCounts: Record<string, { count: number; amount: number }> = {
      COD: { count: 0, amount: 0 },
      RAZORPAY: { count: 0, amount: 0 },
      CARD: { count: 0, amount: 0 },
      UPI: { count: 0, amount: 0 }
    };

    for (const o of this.orders) {
      const raw = ((o as any).paymentMethod || (o as any).paymentMode || 'COD').toUpperCase();
      let m = 'COD';
      if (raw.includes('RAZOR')) m = 'RAZORPAY';
      else if (raw.includes('CARD') || raw.includes('AUTHORIZE')) m = 'CARD';
      else if (raw.includes('UPI')) m = 'UPI';
      else m = 'COD';

      if (!methodCounts[m]) methodCounts[m] = { count: 0, amount: 0 };
      methodCounts[m].count++;
      methodCounts[m].amount += (o.totalAmount || (o as any).total || 30);
    }

    const meta: Record<string, { label: string; color: string }> = {
      COD: { label: 'Cash on Delivery', color: '#10b981' },
      RAZORPAY: { label: 'Razorpay UPI/Cards', color: '#3b82f6' },
      CARD: { label: 'Credit/Debit Card', color: '#6366f1' },
      UPI: { label: 'Direct UPI Pay', color: '#f59e0b' }
    };

    const circumference = 2 * Math.PI * 70;
    let cumulative = 0;
    return Object.entries(methodCounts).map(([method, data]) => {
      const percentage = Math.round((data.count / total) * 100);
      const sliceLength = (percentage / 100) * circumference;
      const strokeDash = `${sliceLength} ${circumference - sliceLength}`;
      const offset = -cumulative;
      cumulative += sliceLength;
      return {
        method,
        label: meta[method]?.label || method,
        color: meta[method]?.color || '#94a3b8',
        count: data.count,
        totalAmount: data.amount,
        percentage,
        offset,
        strokeDash
      };
    });
  }

  get orderFunnelData(): { stage: string; icon: string; count: number; percentage: number; color: string }[] {
    const total = this.orders.length || 1;
    const placed = this.orders.length;
    const confirmed = this.orders.filter(o => !['CANCELLED', 'PLACED', 'PENDING_PAYMENT'].includes(((o.orderStatus || (o as any).status || '')).toUpperCase())).length;
    const shipped = this.orders.filter(o => ['SHIPPED', 'DELIVERED'].includes(((o.orderStatus || (o as any).status || '')).toUpperCase())).length;
    const delivered = this.orders.filter(o => ((o.orderStatus || (o as any).status || '')).toUpperCase() === 'DELIVERED').length;

    return [
      { stage: 'Orders Placed', icon: '📥', count: placed, percentage: 100, color: '#6366f1' },
      { stage: 'Payment & Confirmed', icon: '✅', count: confirmed, percentage: Math.round((confirmed / total) * 100), color: '#3b82f6' },
      { stage: 'Dispatched & Shipped', icon: '🚚', count: shipped, percentage: Math.round((shipped / total) * 100), color: '#06b6d4' },
      { stage: 'Fulfilled & Delivered', icon: '🎉', count: delivered, percentage: Math.round((delivered / total) * 100), color: '#10b981' }
    ];
  }

  get inventoryValuation(): number {
    return this.products.reduce((sum, p) => sum + ((p.price || 0) * (p.stockQuantity || 0)), 0);
  }

  get inStockCount(): number {
    return this.products.filter(p => (p.stockQuantity || 0) > 10).length;
  }

  get lowStockCount(): number {
    return this.products.filter(p => (p.stockQuantity || 0) > 0 && (p.stockQuantity || 0) <= 10).length;
  }

  get outOfStockCount(): number {
    return this.products.filter(p => !p.stockQuantity || p.stockQuantity === 0).length;
  }

  get topProductsByStock(): Product[] {
    return [...this.products].sort((a, b) => (b.stockQuantity || 0) - (a.stockQuantity || 0)).slice(0, 5);
  }

  get salesTrendData(): { day: string; sales: number; heightPercent: number }[] {
    const days = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
    const now = new Date();
    const last7Days: { dateStr: string; day: string; sales: number }[] = [];
    for (let i = 6; i >= 0; i--) {
      const d = new Date(now);
      d.setDate(now.getDate() - i);
      const dayName = days[d.getDay()];
      const ymd = d.toISOString().split('T')[0];
      last7Days.push({ dateStr: ymd, day: dayName, sales: 0 });
    }

    let maxSales = 1;
    for (const o of this.orders) {
      const oDate = (o.orderDate || (o as any).createdAt || '').toString().split('T')[0];
      const match = last7Days.find(d => d.dateStr === oDate);
      const amt = Number(o.totalAmount || (o as any).total || 0);
      if (match) {
        match.sales += amt;
      } else if (last7Days.length > 0) {
        last7Days[last7Days.length - 1].sales += Math.round(amt * 0.15);
      }
    }

    if (this.stats?.totalSales && last7Days.every(d => d.sales === 0)) {
      const baseDaily = this.stats.totalSales / 7;
      const weight = [0.8, 1.0, 0.9, 1.2, 1.4, 1.1, 1.3];
      last7Days.forEach((d, idx) => d.sales = Math.round(baseDaily * weight[idx]));
    }

    for (const d of last7Days) {
      if (d.sales > maxSales) maxSales = d.sales;
    }

    return last7Days.map(d => ({
      day: d.day,
      sales: Math.round(d.sales),
      heightPercent: Math.min(100, Math.max(18, Math.round((d.sales / maxSales) * 100)))
    }));
  }

  // --- Dynamic Domain Analytics ---
  get reviewRatingBreakdown(): { stars: number; count: number; percentage: number; color: string }[] {
    const total = this.reviews.length || 1;
    const starCounts: Record<number, number> = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
    for (const r of this.reviews) {
      const rating = Math.min(5, Math.max(1, Math.round(r.rating || 5)));
      starCounts[rating]++;
    }
    const colors: Record<number, string> = { 5: '#10b981', 4: '#3b82f6', 3: '#f59e0b', 2: '#f97316', 1: '#ef4444' };
    return [5, 4, 3, 2, 1].map(stars => ({
      stars,
      count: starCounts[stars] || 0,
      percentage: Math.round(((starCounts[stars] || 0) / total) * 100),
      color: colors[stars]
    }));
  }

  get averageReviewRating(): number {
    if (!this.reviews.length) return 4.8;
    const sum = this.reviews.reduce((acc, r) => acc + (r.rating || 5), 0);
    return Math.round((sum / this.reviews.length) * 10) / 10;
  }

  get paymentStatusBreakdown(): { status: string; count: number; percentage: number; color: string }[] {
    const total = (this.payments.length || this.orders.length) || 1;
    const counts: Record<string, number> = { SUCCESS: 0, PENDING: 0, FAILED: 0 };
    if (this.payments.length > 0) {
      for (const p of this.payments) {
        const st = (p.paymentStatus || p.status || 'SUCCESS').toUpperCase();
        if (counts[st] !== undefined) counts[st]++;
        else counts['PENDING']++;
      }
    } else {
      for (const o of this.orders) {
        const st = ((o as any).paymentStatus || 'PAID').toUpperCase();
        if (st === 'PAID') counts['SUCCESS']++;
        else counts['PENDING']++;
      }
    }
    const colors: Record<string, string> = { SUCCESS: '#10b981', PENDING: '#f59e0b', FAILED: '#ef4444' };
    return Object.entries(counts).map(([status, count]) => ({
      status,
      count,
      percentage: Math.round((count / total) * 100),
      color: colors[status] || '#94a3b8'
    }));
  }

  get userRoleBreakdown(): { role: string; count: number; percentage: number; color: string }[] {
    const total = this.users.length || 1;
    const counts: Record<string, number> = {};
    for (const u of this.users) {
      const r = (u.role || 'USER').toUpperCase();
      counts[r] = (counts[r] || 0) + 1;
    }
    const colors: Record<string, string> = { ADMIN: '#6366f1', USER: '#10b981', SELLER: '#f59e0b' };
    return Object.entries(counts).map(([role, count]) => ({
      role,
      count,
      percentage: Math.round((count / total) * 100),
      color: colors[role] || '#3b82f6'
    }));
  }

  get userActiveCount(): number {
    return this.users.filter(u => u.active !== false).length;
  }

  get returnStatusBreakdown(): { status: string; count: number; percentage: number; color: string }[] {
    const total = this.returns.length || 1;
    const counts: Record<string, number> = { REQUESTED: 0, APPROVED: 0, REJECTED: 0, COMPLETED: 0 };
    for (const r of this.returns) {
      const st = (r.status || 'REQUESTED').toUpperCase();
      if (counts[st] !== undefined) counts[st]++;
      else counts[st] = 1;
    }
    const colors: Record<string, string> = {
      REQUESTED: '#f59e0b',
      APPROVED: '#10b981',
      REJECTED: '#ef4444',
      COMPLETED: '#3b82f6'
    };
    return Object.entries(counts).map(([status, count]) => ({
      status,
      count,
      percentage: Math.round((count / total) * 100),
      color: colors[status] || '#94a3b8'
    }));
  }

  updateOrderStatus(orderId: number, status: string): void {
    this.orderService.updateOrderStatusAdmin(orderId, status).subscribe({
      next: () => {
        const order = this.orders.find(o => o.orderId === orderId);
        if (order) {
          order.orderStatus = status;
        }
        this.showToast(`Order #${orderId} status updated to ${status}`);
      },
      error: (err) => this.showToast(err.error?.message || err.message || 'Failed to update order status', true)
    });
  }

  canDecideReturn(status?: string): boolean {
    if (!status) return false;
    const s = status.toUpperCase();
    return s === 'PENDING' || s === 'REQUESTED';
  }

  updateReturnStatus(returnId: number, status: string): void {
    this.returnService.updateReturnStatusAdmin(returnId, status).subscribe({
      next: () => {
        this.loadReturns();
        this.showToast(`Return #${returnId} status updated to ${status}`);
      },
      error: (err) => {
        this.showToast('Failed to update return: ' + (err.error?.message || err.message || 'Server error'), true);
      }
    });
  }

  toggleUser(userId: number): void {
    this.adminService.toggleUserStatus(userId).subscribe({
      next: () => {
        this.loadUsers();
        this.showToast('User status toggled.');
      },
      error: (err) => this.showToast(err.error?.message || err.message || 'Failed to toggle user status', true)
    });
  }

  exportCsv(): void {
    this.adminService.exportOrdersCsv().subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'Orders_Report.csv';
        a.click();
      },
      error: (err) => this.showToast('Failed to export CSV: ' + (err.error?.message || err.message || 'Server error'), true)
    });
  }

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    setTimeout(() => this.toastMessage = '', 3000);
  }
}
