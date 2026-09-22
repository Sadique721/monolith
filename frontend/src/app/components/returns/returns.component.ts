import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ReturnService } from '../../services/return.service';
import { OrderService } from '../../services/order.service';
import { ReturnRequest } from '../../models/review.model';

@Component({
  selector: 'app-returns',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="container section">
      <!-- Toast Alert -->
      <div class="toast-container" *ngIf="returnToastMsg" style="position: fixed; top: 80px; right: 20px; z-index: 2000000;">
        <div class="toast toast-info" style="background: #1e293b; color: #fff; padding: 0.8rem 1.2rem; border-radius: 12px; box-shadow: 0 8px 24px rgba(0,0,0,0.3);">
          {{ returnToastMsg }}
        </div>
      </div>

      <div class="returns-header flex-between mb-6 flex-wrap gap-4">
        <div>
          <h1 class="returns-title flex-center gap-2" style="display: inline-flex;">
            <span>🔄 My Return & Refund Requests</span>
            <span class="badge badge-primary" *ngIf="returns.length > 0">{{ returns.length }} Total</span>
          </h1>
          <p class="text-muted text-sm mt-1">Track RMA approvals, transit inspection, and refund processing</p>
        </div>
        <button type="button" class="btn btn-primary" (click)="openCreateReturnModal()">
          ➕ Request Return
        </button>
      </div>

      <!-- Returns Search, Filter, Sort & Pagination Toolbar -->
      <div class="returns-toolbar glass-card mb-6" *ngIf="returns.length > 0">
        <div class="toolbar-top-row">
          <div class="search-box">
            <span class="search-icon">🔍</span>
            <input type="text" 
                   [(ngModel)]="searchQuery" 
                   (input)="currentPage = 1"
                   placeholder="Search by Return ID (#RET-1), Order ID, Product, or Reason..." 
                   class="toolbar-input" />
            <button *ngIf="searchQuery" class="clear-search-btn" (click)="searchQuery = ''; currentPage = 1">✕</button>
          </div>

          <div class="toolbar-controls">
            <div class="control-item">
              <label class="control-label">Status:</label>
              <select [(ngModel)]="statusFilter" (change)="currentPage = 1" class="toolbar-select">
                <option value="ALL">All Statuses</option>
                <option value="REQUESTED">REQUESTED</option>
                <option value="PENDING">PENDING</option>
                <option value="APPROVED">APPROVED</option>
                <option value="REJECTED">REJECTED</option>
                <option value="COMPLETED">COMPLETED</option>
              </select>
            </div>

            <div class="control-item">
              <label class="control-label">Sort:</label>
              <select [(ngModel)]="sortBy" (change)="currentPage = 1" class="toolbar-select">
                <option value="newest">🕒 Newest First</option>
                <option value="oldest">⏳ Oldest First</option>
              </select>
            </div>

            <div class="control-item">
              <label class="control-label">Show:</label>
              <select [(ngModel)]="pageSize" (change)="onPageSizeChange(pageSize)" class="toolbar-select size-select">
                <option *ngFor="let opt of pageSizeOptions" [ngValue]="opt">{{ opt }} per page</option>
              </select>
            </div>
          </div>
        </div>
      </div>

      <div *ngIf="loading" class="text-center py-12 glass-card">
        <div class="spinner-sm mb-3"></div>
        <p class="text-muted">Fetching return requests from database...</p>
      </div>

      <div *ngIf="!loading && returns.length === 0" class="empty-cart glass-card text-center py-16">
        <div style="font-size: 3rem;" class="mb-3">🔄</div>
        <h2>No Return Requests</h2>
        <p class="text-muted mt-2">You haven't requested any product returns yet.</p>
        <div style="display: flex; justify-content: center; gap: 0.75rem; margin-top: 1.5rem; flex-wrap: wrap;">
          <button type="button" class="btn btn-primary" (click)="openCreateReturnModal()">
            ➕ Request Return
          </button>
          <a routerLink="/orders" class="btn btn-secondary">View My Orders →</a>
        </div>
      </div>

      <!-- No Match State -->
      <div *ngIf="!loading && returns.length > 0 && filteredReturns.length === 0" class="glass-card text-center py-12">
        <span style="font-size: 2rem;">🔍</span>
        <h3 class="mt-2">No matching return requests</h3>
        <p class="text-muted mt-1">No returns match your search query "{{ searchQuery }}" or filter.</p>
        <button class="btn btn-sm btn-outline mt-4" (click)="searchQuery = ''; statusFilter = 'ALL'; currentPage = 1">
          Reset Filter
        </button>
      </div>

      <div *ngIf="!loading && filteredReturns.length > 0" class="returns-list glass-card">
        <div class="table-responsive">
          <table class="table">
            <thead>
              <tr>
                <th>Return ID</th>
                <th>Order ID</th>
                <th>Product</th>
                <th>Reason</th>
                <th>Status</th>
                <th>Date</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let ret of paginatedReturns">
                <td><strong class="id-tag">#RET-{{ ret.returnId }}</strong></td>
                <td>
                  <a [routerLink]="['/orders']" class="order-link">
                    #{{ ret.orderId }}
                  </a>
                </td>
                <td>
                  <div class="product-name-cell">
                    <span class="product-icon">📦</span>
                    <span>{{ ret.productName || 'Product #' + ret.productId }}</span>
                  </div>
                </td>
                <td>
                  <span class="reason-text">{{ ret.reason || 'General Return' }}</span>
                </td>
                <td>
                  <span class="badge" [ngClass]="{
                    'badge-warning': ret.status === 'PENDING' || ret.status === 'REQUESTED',
                    'badge-success': ret.status === 'APPROVED' || ret.status === 'COMPLETED',
                    'badge-danger': ret.status === 'REJECTED',
                    'badge-info': ret.status === 'REFUNDED'
                  }">
                    {{ ret.status }}
                  </span>
                </td>
                <td class="date-cell">{{ ret.createdAt | date:'mediumDate' }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Returns Pagination Footer -->
        <div class="returns-pagination-bar flex-between p-4">
          <div class="pagination-summary text-muted text-xs">
            Showing <strong>{{ ((currentPage - 1) * pageSize) + 1 }}</strong> to <strong>{{ Math.min(currentPage * pageSize, filteredReturns.length) }}</strong> of <strong>{{ filteredReturns.length }}</strong> requests
          </div>

          <div class="pagination-buttons flex-center gap-1" *ngIf="totalPages > 1">
            <button class="page-nav-btn" [disabled]="currentPage === 1" (click)="onPageChange(currentPage - 1)">
              ‹ Prev
            </button>

            <button *ngFor="let p of [].constructor(totalPages); let i = index" 
                    class="page-num-btn" 
                    [class.active]="currentPage === (i + 1)" 
                    (click)="onPageChange(i + 1)">
              {{ i + 1 }}
            </button>

            <button class="page-nav-btn" [disabled]="currentPage === totalPages" (click)="onPageChange(currentPage + 1)">
              Next ›
            </button>
          </div>
        </div>
      </div>

      <!-- Create Return Request Modal -->
      <div class="modal-backdrop" *ngIf="showCreateReturnModal" (click)="showCreateReturnModal = false">
        <div class="modal-content" (click)="$event.stopPropagation()">
          <div class="modal-header flex-between mb-3">
            <div>
              <h2>➕ Create Return Request</h2>
              <p class="text-muted font-sm mt-1">Select an item from your delivered orders</p>
            </div>
            <button type="button" class="btn btn-xs btn-outline" (click)="showCreateReturnModal = false">✕</button>
          </div>

          <div *ngIf="loadingOrders" class="text-center py-6">
            <div class="spinner-sm mb-2"></div>
            <p class="text-muted font-sm">Fetching eligible delivered orders...</p>
          </div>

          <div *ngIf="!loadingOrders && eligibleReturnItems.length === 0" class="text-center py-6">
            <p class="text-muted mb-2">No delivered orders eligible for return found.</p>
            <p class="text-xs text-muted">Returns can only be requested for orders with <strong>DELIVERED</strong> status.</p>
            <a routerLink="/orders" class="btn btn-sm btn-primary mt-3" (click)="showCreateReturnModal = false">View My Orders</a>
          </div>

          <div *ngIf="!loadingOrders && eligibleReturnItems.length > 0">
            <div class="form-group mb-3">
              <label>Select Item to Return</label>
              <select [(ngModel)]="selectedEligibleIndex" class="form-control" (change)="onEligibleItemSelected()">
                <option *ngFor="let item of eligibleReturnItems; let idx = index" [value]="idx">
                  Order #{{ item.orderId }} - {{ item.productName }} (₹{{ item.price | number:'1.2-2' }})
                </option>
              </select>
            </div>

            <div class="form-group mb-3" *ngIf="selectedItem">
              <label>Reason for Return</label>
              <select [(ngModel)]="newReturnReason" class="form-control">
                <option value="Defective / Damaged Item">Defective / Damaged Item</option>
                <option value="Wrong Item Delivered">Wrong Item Delivered</option>
                <option value="Quality Not as Expected">Quality Not as Expected</option>
                <option value="Changed Mind">Changed Mind</option>
              </select>
            </div>

            <div class="form-group mb-4" *ngIf="selectedItem">
              <label>Detailed Comments</label>
              <textarea [(ngModel)]="newReturnComment" rows="3" class="form-control" placeholder="Provide extra details for store admin review..."></textarea>
            </div>

            <div class="flex-end gap-2 mt-4">
              <button type="button" class="btn btn-secondary" (click)="showCreateReturnModal = false">Cancel</button>
              <button type="button" class="btn btn-primary" [disabled]="submittingNewReturn || !selectedItem" (click)="submitNewReturn()">
                <span *ngIf="!submittingNewReturn">Submit Return Request</span>
                <span *ngIf="submittingNewReturn">Submitting...</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .returns-title { font-size: 1.85rem; font-weight: 800; color: #0f172a; }
    
    .returns-toolbar {
      padding: 1.1rem 1.5rem;
      border: 1px solid rgba(99, 102, 241, 0.15);
      border-radius: 14px;
    }
    .toolbar-top-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 1rem;
    }
    .search-box {
      position: relative;
      flex: 1;
      min-width: 280px;
    }
    .search-icon {
      position: absolute;
      left: 12px;
      top: 50%;
      transform: translateY(-50%);
      font-size: 0.9rem;
      color: #94a3b8;
    }
    .toolbar-input {
      width: 100%;
      padding: 0.65rem 2.2rem 0.65rem 2.4rem;
      border: 1.5px solid #e2e8f0;
      border-radius: 10px;
      font-size: 0.88rem;
      outline: none;
      background: #ffffff;
      transition: all 0.2s ease;
    }
    .toolbar-input:focus {
      border-color: #6366f1;
      box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.12);
    }
    .clear-search-btn {
      position: absolute;
      right: 10px;
      top: 50%;
      transform: translateY(-50%);
      background: none;
      border: none;
      color: #94a3b8;
      cursor: pointer;
      font-size: 0.8rem;
    }
    .toolbar-controls {
      display: flex;
      align-items: center;
      gap: 1rem;
      flex-wrap: wrap;
    }
    .control-item {
      display: flex;
      align-items: center;
      gap: 0.4rem;
    }
    .control-label {
      font-size: 0.78rem;
      font-weight: 700;
      color: #64748b;
      white-space: nowrap;
    }
    .toolbar-select {
      padding: 0.55rem 0.9rem;
      border: 1.5px solid #e2e8f0;
      border-radius: 10px;
      font-size: 0.84rem;
      font-weight: 600;
      background: #ffffff;
      color: #1e293b;
      outline: none;
      cursor: pointer;
    }
    .toolbar-select:focus { border-color: #6366f1; }

    .returns-list {
      border-radius: 16px;
      overflow: hidden;
      border: 1px solid rgba(99, 102, 241, 0.12);
    }
    .table-responsive { overflow-x: auto; }
    .table { width: 100%; border-collapse: collapse; text-align: left; }
    .table th, .table td { padding: 1.1rem 1.25rem; border-bottom: 1px solid var(--border-color); }
    .table th { background: #f8fafc; font-weight: 800; font-size: 0.78rem; text-transform: uppercase; letter-spacing: 0.5px; color: #64748b; }
    .table tbody tr:hover { background: #f8faff; }

    .id-tag {
      background: #eef2ff;
      color: #4338ca;
      padding: 0.2rem 0.55rem;
      border-radius: 6px;
      font-size: 0.82rem;
    }
    .order-link {
      color: #6366f1;
      font-weight: 700;
      text-decoration: none;
    }
    .order-link:hover { text-decoration: underline; }
    .product-name-cell {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      font-weight: 600;
      color: #1e293b;
    }
    .reason-text { font-size: 0.88rem; color: #475569; }
    .date-cell { font-size: 0.82rem; color: #64748b; }

    .returns-pagination-bar {
      border-top: 1px solid #f1f5f9;
      background: #fafbff;
    }
    .page-nav-btn {
      padding: 0.45rem 0.85rem;
      border: 1.5px solid #e2e8f0;
      background: #ffffff;
      color: #1e293b;
      border-radius: 8px;
      font-size: 0.82rem;
      font-weight: 700;
      cursor: pointer;
      transition: all 0.15s ease;
    }
    .page-nav-btn:hover:not(:disabled) {
      border-color: #6366f1;
      color: #4f46e5;
      background: #eef2ff;
    }
    .page-nav-btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .page-num-btn {
      min-width: 34px;
      height: 34px;
      border: 1.5px solid #e2e8f0;
      background: #ffffff;
      color: #1e293b;
      border-radius: 8px;
      font-size: 0.82rem;
      font-weight: 700;
      cursor: pointer;
      transition: all 0.15s ease;
    }
    .page-num-btn:hover:not(.active) {
      border-color: #6366f1;
      background: #eef2ff;
      color: #4f46e5;
    }
    .page-num-btn.active {
      background: #6366f1;
      border-color: #6366f1;
      color: #ffffff;
      box-shadow: 0 2px 8px rgba(99, 102, 241, 0.35);
    }
    .modal-backdrop {
      z-index: 1000000 !important;
    }
    @media (max-width: 768px) {
      .modal-backdrop {
        z-index: 1000000 !important;
      }
      .modal-content {
        position: fixed !important;
        top: 65px !important;
        bottom: 85px !important;
        left: 12px !important;
        right: 12px !important;
        margin: 0 auto !important;
        max-width: 600px !important;
        width: auto !important;
        height: auto !important;
        max-height: none !important;
        padding: 1.25rem 1rem !important;
        border-radius: 20px !important;
        box-shadow: 0 16px 48px rgba(0, 0, 0, 0.35) !important;
        overflow-y: auto !important;
        -webkit-overflow-scrolling: touch !important;
        box-sizing: border-box !important;
        z-index: 1000001 !important;
      }
      .modal-content .flex-end {
        display: flex !important;
        gap: 0.5rem !important;
        margin-top: 1.25rem !important;
      }
      .modal-content .flex-end button {
        flex: 1 !important;
        padding: 0.75rem !important;
        font-size: 0.95rem !important;
      }
    }
  `]
})
export class ReturnsComponent implements OnInit {
  returnService = inject(ReturnService);
  orderService = inject(OrderService);
  returns: ReturnRequest[] = [];
  loading = true;
  Math = Math;

  // Search, Filter, Sort & Pagination
  searchQuery = '';
  statusFilter = 'ALL';
  sortBy: 'newest' | 'oldest' = 'newest';
  currentPage = 1;
  pageSize = 10;
  pageSizeOptions = [10, 25, 50, 100];

  // Return Creation Modal State
  showCreateReturnModal = false;
  loadingOrders = false;
  eligibleReturnItems: any[] = [];
  selectedEligibleIndex = 0;
  selectedItem: any = null;
  newReturnReason = 'Defective / Damaged Item';
  newReturnComment = '';
  submittingNewReturn = false;
  returnToastMsg = '';

  showToast(msg: string): void {
    this.returnToastMsg = msg;
    setTimeout(() => {
      if (this.returnToastMsg === msg) this.returnToastMsg = '';
    }, 4000);
  }

  loadReturns(): void {
    this.loading = true;
    this.returnService.getMyReturns().subscribe({
      next: (list) => {
        this.returns = list || [];
        this.loading = false;
      },
      error: () => {
        this.returns = [];
        this.loading = false;
      }
    });
  }

  openCreateReturnModal(): void {
    this.showCreateReturnModal = true;
    this.loadingOrders = true;
    this.eligibleReturnItems = [];
    this.selectedItem = null;

    this.orderService.getMyOrders().subscribe({
      next: (res: any) => {
        this.loadingOrders = false;
        const list = Array.isArray(res) ? res : (res?.content || []);
        const items: any[] = [];
        list.forEach((order: any) => {
          if (order.orderStatus === 'DELIVERED' && order.items && order.items.length > 0) {
            order.items.forEach((item: any) => {
              items.push({
                orderId: order.orderId,
                productId: item.productId,
                productName: item.productName || ('Product #' + item.productId),
                quantity: item.quantity || 1,
                price: item.price || 0
              });
            });
          }
        });
        this.eligibleReturnItems = items;
        if (items.length > 0) {
          this.selectedEligibleIndex = 0;
          this.selectedItem = items[0];
        }
      },
      error: () => {
        this.loadingOrders = false;
        this.eligibleReturnItems = [];
      }
    });
  }

  onEligibleItemSelected(): void {
    this.selectedItem = this.eligibleReturnItems[this.selectedEligibleIndex] || null;
  }

  submitNewReturn(): void {
    if (!this.selectedItem) return;
    this.submittingNewReturn = true;

    this.returnService.createReturnRequest({
      orderId: this.selectedItem.orderId,
      productId: this.selectedItem.productId,
      quantity: this.selectedItem.quantity || 1,
      reason: this.newReturnComment.trim() || this.newReturnReason
    }).subscribe({
      next: () => {
        this.submittingNewReturn = false;
        this.showCreateReturnModal = false;
        this.newReturnComment = '';
        this.showToast('Return request submitted successfully!');
        this.loadReturns();
      },
      error: (err) => {
        this.submittingNewReturn = false;
        this.showToast(err.error?.message || 'Failed to submit return request');
      }
    });
  }

  ngOnInit(): void {
    this.loadReturns();
  }

  get filteredReturns(): ReturnRequest[] {
    let list = [...this.returns];

    if (this.statusFilter !== 'ALL') {
      list = list.filter(r => (r.status || '').toUpperCase() === this.statusFilter);
    }

    if (this.searchQuery.trim()) {
      const q = this.searchQuery.trim().toLowerCase();
      list = list.filter(r => 
        String(r.returnId).includes(q) ||
        String(r.orderId).includes(q) ||
        (r.productName || '').toLowerCase().includes(q) ||
        (r.reason || '').toLowerCase().includes(q) ||
        (r.status || '').toLowerCase().includes(q)
      );
    }

    list.sort((a, b) => {
      if (this.sortBy === 'newest') {
        return (b.returnId || 0) - (a.returnId || 0);
      } else {
        return (a.returnId || 0) - (b.returnId || 0);
      }
    });

    return list;
  }

  get paginatedReturns(): ReturnRequest[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredReturns.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.ceil(this.filteredReturns.length / this.pageSize) || 1;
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
}
