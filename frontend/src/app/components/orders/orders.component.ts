import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { OrderService } from '../../services/order.service';
import { ReturnService } from '../../services/return.service';
import { NotificationService } from '../../services/notification.service';
import { Order, OrderItem } from '../../models/order.model';

@Component({
  selector: 'app-orders',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './orders.component.html',
  styleUrls: ['./orders.component.css']
})
export class OrdersComponent implements OnInit {
  orderService = inject(OrderService);
  returnService = inject(ReturnService);
  notificationService = inject(NotificationService);

  orders: Order[] = [];
  loading = true;
  toastMessage = '';
  Math = Math;

  // Search, Filter, Sort & Pagination
  orderSearch = '';
  statusFilter = 'ALL';
  orderSortBy: 'newest' | 'oldest' | 'amount-high' | 'amount-low' = 'newest';
  currentPage = 1;
  pageSize = 10;
  pageSizeOptions = [10, 25, 50, 100];
  expandedOrders: Record<number, boolean> = {};

  // Return modal
  showReturnModal = false;
  selectedOrder: Order | null = null;
  selectedItem: OrderItem | null = null;
  returnReason = 'Defective / Damaged Item';
  returnComment = '';
  submittingReturn = false;

  toggleExpand(orderId: number): void {
    this.expandedOrders[orderId] = !this.expandedOrders[orderId];
  }

  isExpanded(orderId: number): boolean {
    return !!this.expandedOrders[orderId];
  }

  get filteredOrders(): Order[] {
    let list = [...this.orders];

    // Hide PENDING_PAYMENT orders from customers — these are draft/unpaid orders
    // that were created for gateway payment (CARD/RAZORPAY) but payment was not confirmed.
    list = list.filter(o => {
      const s = (o.orderStatus || '').toUpperCase();
      return s !== 'PENDING_PAYMENT';
    });

    // Status Filter
    if (this.statusFilter !== 'ALL') {
      list = list.filter(o => {
        const s = (o.orderStatus || '').toUpperCase();
        if (this.statusFilter === 'ACTIVE') {
          return s === 'PLACED' || s === 'PENDING' || s === 'CONFIRMED' || s === 'PROCESSING' || s === 'SHIPPED';
        }
        if (this.statusFilter === 'PLACED') {
          return s === 'PLACED' || s === 'PENDING';
        }
        return s === this.statusFilter;
      });
    }

    // Search Query (Order ID, Product Name, Payment Method)
    if (this.orderSearch.trim()) {
      const q = this.orderSearch.trim().toLowerCase();
      list = list.filter(o => {
        const idMatch = String(o.orderId).includes(q);
        const statusMatch = (o.orderStatus || '').toLowerCase().includes(q);
        const payMatch = (o.paymentMethod || '').toLowerCase().includes(q);
        const itemMatch = (o.items || []).some(item => 
          (item.productName || '').toLowerCase().includes(q) ||
          String(item.productId).includes(q)
        );
        return idMatch || statusMatch || payMatch || itemMatch;
      });
    }

    // Sorting (Default: Newest first descending)
    list.sort((a, b) => {
      if (this.orderSortBy === 'newest') {
        const timeA = new Date(a.orderDate || 0).getTime();
        const timeB = new Date(b.orderDate || 0).getTime();
        return timeB !== timeA ? timeB - timeA : (b.orderId || 0) - (a.orderId || 0);
      } else if (this.orderSortBy === 'oldest') {
        const timeA = new Date(a.orderDate || 0).getTime();
        const timeB = new Date(b.orderDate || 0).getTime();
        return timeA !== timeB ? timeA - timeB : (a.orderId || 0) - (b.orderId || 0);
      } else if (this.orderSortBy === 'amount-high') {
        return (b.totalAmount || 0) - (a.totalAmount || 0);
      } else if (this.orderSortBy === 'amount-low') {
        return (a.totalAmount || 0) - (b.totalAmount || 0);
      }
      return 0;
    });

    return list;
  }

  get paginatedOrders(): Order[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredOrders.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.ceil(this.filteredOrders.length / this.pageSize) || 1;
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

  getProgressPercent(status: string): number {
    const s = (status || '').toUpperCase();
    switch (s) {
      case 'DELIVERED': return 100;
      case 'SHIPPED': return 75;
      case 'PROCESSING': return 50;
      case 'CONFIRMED': return 25;
      case 'PENDING':
      case 'PENDING_PAYMENT': return 12;
      default: return 0;
    }
  }

  isStepCompleted(status: string, stepIndex: number): boolean {
    const s = (status || '').toUpperCase();
    if (s === 'CANCELLED') return false;
    const rankMap: Record<string, number> = {
      'PENDING_PAYMENT': 1,
      'PENDING': 1,
      'CONFIRMED': 2,
      'PROCESSING': 3,
      'SHIPPED': 4,
      'DELIVERED': 5
    };
    const currentRank = rankMap[s] || 1;
    return currentRank >= stepIndex;
  }

  isStepActive(status: string, stepIndex: number): boolean {
    const s = (status || '').toUpperCase();
    if (s === 'CANCELLED') return false;
    const rankMap: Record<string, number> = {
      'PENDING_PAYMENT': 1,
      'PENDING': 1,
      'CONFIRMED': 2,
      'PROCESSING': 3,
      'SHIPPED': 4,
      'DELIVERED': 5
    };
    return (rankMap[s] || 1) === stepIndex;
  }

  getStepDate(orderDate: any, stepIndex: number): string {
    if (!orderDate) return '';
    const base = new Date(orderDate);
    if (isNaN(base.getTime())) return '';
    // Add realistic milestone offsets for visual timeline demonstration
    const d = new Date(base.getTime());
    if (stepIndex === 2) d.setHours(d.getHours() + 2);
    if (stepIndex === 3) d.setHours(d.getHours() + 8);
    if (stepIndex === 4) d.setDate(d.getDate() + 1);
    if (stepIndex === 5) d.setDate(d.getDate() + 3);
    
    return d.toLocaleDateString('en-IN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
  }

  ngOnInit(): void {
    this.loadOrders();
    this.notificationService.loadNotifications().subscribe({ error: () => {} });
  }

  loadOrders(): void {
    this.loading = true;
    this.orderService.getMyOrders().subscribe({
      next: (res: any) => {
        const list = Array.isArray(res) ? res : (res?.content || []);
        // Map customerId to userId for display compatibility
        this.orders = list.map((o: any) => ({ ...o, userId: o.customerId || o.userId }));
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.orders = [];
      }
    });
  }

  cancelOrder(order: Order): void {
    if (!confirm(`Are you sure you want to cancel Order #${order.orderId}?`)) return;

    this.orderService.cancelOrder(order.orderId).subscribe({
      next: (updated) => {
        order.orderStatus = updated.orderStatus;
        this.showToast(`Order #${order.orderId} has been cancelled.`);
      },
      error: (err) => this.showToast(err.error?.message || 'Could not cancel order', true)
    });
  }

  openReturnModal(order: Order, item: OrderItem): void {
    this.selectedOrder = order;
    this.selectedItem = item;
    this.showReturnModal = true;
  }

  submitReturn(): void {
    if (!this.selectedOrder || !this.selectedItem) return;
    this.submittingReturn = true;

    this.returnService.createReturnRequest({
      orderId: this.selectedOrder.orderId,
      productId: this.selectedItem.productId,
      quantity: this.selectedItem.quantity || 1,
      reason: this.returnComment.trim() || this.returnReason
    }).subscribe({
      next: () => {
        this.submittingReturn = false;
        this.showReturnModal = false;
        this.returnComment = '';
        this.showToast('Return request submitted to store admin successfully!');
      },
      error: (err) => {
        this.submittingReturn = false;
        this.showToast(err.error?.message || 'Failed to submit return request', true);
      }
    });
  }

  downloadingInvoiceId: number | null = null;
  viewingInvoiceId: number | null = null;

  downloadInvoice(orderId: number): void {
    this.downloadingInvoiceId = orderId;
    this.orderService.downloadInvoice(orderId).subscribe({
      next: (blob: Blob) => {
        this.downloadingInvoiceId = null;
        const fileName = `Invoice_Order_${orderId}.pdf`;
        // Create proper PDF blob (ensures correct MIME type)
        const pdfBlob = new Blob([blob], { type: 'application/pdf' });

        // IE/Edge legacy fallback
        if ((window.navigator as any)?.msSaveOrOpenBlob) {
          (window.navigator as any).msSaveOrOpenBlob(pdfBlob, fileName);
          this.showToast(`📄 Invoice_Order_${orderId}.pdf downloaded!`);
          return;
        }

        const url = window.URL.createObjectURL(pdfBlob);
        const a = document.createElement('a');
        a.style.display = 'none';
        a.href = url;
        // setAttribute ensures the download name is set even in strict browsers
        a.setAttribute('download', fileName);
        // *** KEY FIX: must be in DOM for Chrome/Edge to honour the download attribute ***
        document.body.appendChild(a);
        a.click();
        setTimeout(() => {
          document.body.removeChild(a);
          window.URL.revokeObjectURL(url);
        }, 1500);
        this.showToast(`📄 Invoice_Order_${orderId}.pdf downloaded!`);
      },
      error: () => {
        this.downloadingInvoiceId = null;
        this.printOrderInvoiceFallback(orderId);
      }
    });
  }

  /** Opens invoice as inline PDF in new tab – ideal for mobile (iOS Safari / Android Chrome) */
  viewInvoice(orderId: number): void {
    this.viewingInvoiceId = orderId;
    this.orderService.downloadInvoice(orderId).subscribe({
      next: (blob: Blob) => {
        this.viewingInvoiceId = null;
        const pdfBlob = new Blob([blob], { type: 'application/pdf' });
        const url = window.URL.createObjectURL(pdfBlob);
        window.open(url, '_blank');
        // Revoke after a generous delay so the new tab can load it
        setTimeout(() => window.URL.revokeObjectURL(url), 30000);
      },
      error: () => {
        this.viewingInvoiceId = null;
        this.showToast('Could not load invoice for viewing', true);
      }
    });
  }

  printOrderInvoiceFallback(orderId: number): void {
    const order = this.orders.find(o => o.orderId === orderId);
    if (!order) {
      this.showToast('Could not find order details', true);
      return;
    }
    const printWindow = window.open('', '_blank', 'width=850,height=900');
    if (!printWindow) {
      this.showToast('Please allow popups to view/print your invoice', true);
      return;
    }
    const itemsHtml = (order.items || []).map((item, idx) => `
      <tr>
        <td style="padding:10px 8px;border-bottom:1px solid #e2e8f0;">${idx + 1}</td>
        <td style="padding:10px 8px;border-bottom:1px solid #e2e8f0;font-weight:600;">${item.productName || 'Product #' + item.productId}</td>
        <td style="padding:10px 8px;border-bottom:1px solid #e2e8f0;text-align:right;">${item.quantity}</td>
        <td style="padding:10px 8px;border-bottom:1px solid #e2e8f0;text-align:right;">₹${item.price}</td>
        <td style="padding:10px 8px;border-bottom:1px solid #e2e8f0;text-align:right;font-weight:700;">₹${(item.totalPrice || item.subtotal || item.price * item.quantity).toFixed(2)}</td>
      </tr>
    `).join('');

    printWindow.document.write(`
      <!DOCTYPE html>
      <html>
      <head>
        <title>Invoice - Order #${orderId}</title>
        <style>
          body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; color: #1e293b; padding: 40px; margin: 0; background: #fff; }
          .header { display: flex; justify-content: space-between; border-bottom: 2px solid #4f46e5; padding-bottom: 20px; margin-bottom: 25px; }
          .brand { font-size: 28px; font-weight: 800; color: #4f46e5; }
          .inv-title { text-align: right; }
          table { width: 100%; border-collapse: collapse; margin-top: 25px; }
          th { background: #1e293b; color: white; padding: 10px 8px; text-align: left; font-size: 13px; }
          .totals { margin-top: 25px; width: 320px; margin-left: auto; }
          .totals-row { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid #e2e8f0; font-size: 14px; }
          .grand-total { font-weight: 800; font-size: 17px; color: #4f46e5; border-top: 2px solid #4f46e5; padding-top: 10px; }
          .btn-print { margin-top: 35px; padding: 12px 24px; background: #4f46e5; color: white; border: none; border-radius: 8px; font-size: 15px; font-weight: 700; cursor: pointer; }
          @media print { .btn-print { display: none; } }
        </style>
      </head>
      <body>
        <div class="header">
          <div>
            <div class="brand">EntityKart</div>
            <div style="font-size:12px;color:#64748b;margin-top:4px;">India's Premier Verified E-Commerce Platform</div>
            <div style="font-size:12px;color:#64748b;">GSTIN: 24AAACE1234F1Z5 | Support: entitykart@gmail.com</div>
          </div>
          <div class="inv-title">
            <h2 style="margin:0;color:#0f172a;font-size:20px;">TAX INVOICE</h2>
            <div style="font-size:13px;font-weight:700;margin-top:4px;">Invoice No: INV-2026-${orderId}</div>
            <div style="font-size:12px;color:#64748b;">Order Date: ${order.orderDate || new Date().toLocaleDateString()}</div>
          </div>
        </div>
        <div style="display:flex;justify-content:space-between;background:#f8fafc;padding:16px;border-radius:8px;border:1px solid #e2e8f0;">
          <div>
            <div style="font-size:11px;font-weight:700;color:#64748b;text-transform:uppercase;">Delivery Destination:</div>
            <div style="font-weight:700;margin-top:4px;">${order.shippingAddress || 'Default Customer Address'}</div>
          </div>
          <div>
            <div style="font-size:11px;font-weight:700;color:#64748b;text-transform:uppercase;">Payment Details:</div>
            <div style="font-weight:700;color:#10b981;margin-top:4px;">${order.paymentStatus || 'PAID'} (${order.paymentMethod || 'Instant UPI'})</div>
          </div>
        </div>
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>Item Description</th>
              <th style="text-align:right;">Qty</th>
              <th style="text-align:right;">Price</th>
              <th style="text-align:right;">Total</th>
            </tr>
          </thead>
          <tbody>
            ${itemsHtml}
          </tbody>
        </table>
        <div class="totals">
          <div class="totals-row"><span>Items Subtotal:</span><span>₹${(order.totalAmount || 0).toFixed(2)}</span></div>
          <div class="totals-row"><span>Shipping Fee:</span><span style="color:#10b981;">FREE</span></div>
          <div class="totals-row grand-total"><span>Grand Total:</span><span>₹${(order.totalAmount || 0).toFixed(2)}</span></div>
        </div>
        <div style="text-align:center;">
          <button class="btn-print" onclick="window.print()">🖨️ Print / Save as PDF</button>
        </div>
      </body>
      </html>
    `);
    printWindow.document.close();
    this.showToast('📄 Printable invoice generated!');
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
