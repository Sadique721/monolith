import { Component, inject, HostListener, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { CartService } from '../../services/cart.service';
import { WishlistService } from '../../services/wishlist.service';
import { ProductService } from '../../services/product.service';
import { NotificationService, UserNotification } from '../../services/notification.service';
import { UserService } from '../../services/user.service';
import { Category } from '../../models/product.model';
import { getCategoryMeta } from '../../utils/category-meta.util';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent {
  getCategoryMeta = getCategoryMeta;
  authService       = inject(AuthService);
  userService       = inject(UserService);
  cartService       = inject(CartService);
  wishlistService   = inject(WishlistService);
  productService    = inject(ProductService);
  notificationService = inject(NotificationService);
  router            = inject(Router);

  searchQuery      = '';
  mobileMenuOpen   = false;
  userMenuOpen     = false;
  notifPanelOpen   = false;
  showAllNotifs    = false;
  avatarLoadFailed = false;
  categories: Category[] = [];

  onAvatarError(): void {
    this.avatarLoadFailed = true;
  }

  constructor() {
    effect(() => {
      const user = this.authService.currentUser();
      if (user?.profilePicURL) {
        this.avatarLoadFailed = false;
      }
    });
    if (this.authService.isLoggedIn()) {
      this.userService.getProfile().subscribe({
        next: (u) => {
          if (u && u.profilePicURL) {
            this.authService.updateCurrentUser({
              name: u.name,
              profilePicURL: u.profilePicURL
            });
          }
        },
        error: () => {}
      });
      this.cartService.getCart().subscribe({ error: () => {} });
      this.wishlistService.getWishlist().subscribe({ error: () => {} });
      // Load notifications from backend
      this.notificationService.loadNotifications().subscribe({ error: () => {} });
    }

    this.authService.authEvents$.subscribe(evt => {
      if (evt === 'LOGIN') {
        this.userService.getProfile().subscribe({
          next: (u) => {
            if (u && u.profilePicURL) {
              this.authService.updateCurrentUser({
                name: u.name,
                profilePicURL: u.profilePicURL
              });
            }
          },
          error: () => {}
        });
      }
    });

    this.productService.getCategories().subscribe({
      next: (cats) => this.categories = (cats || []).slice(0, 8),
      error: () => {}
    });
  }

  toggleUserMenu(event?: MouseEvent): void {
    if (event) event.stopPropagation();
    this.userMenuOpen = !this.userMenuOpen;
    if (this.userMenuOpen) this.notifPanelOpen = false;
  }

  selectedNotifForModal: UserNotification | null = null;

  closeUserMenu(): void {
    this.userMenuOpen = false;
  }

  toggleNotifPanel(event?: MouseEvent): void {
    if (event) event.stopPropagation();
    this.notifPanelOpen = !this.notifPanelOpen;
    if (this.notifPanelOpen) {
      this.userMenuOpen = false;
      this.notificationService.loadNotifications().subscribe({
        next: () => this.notificationService.markAllRead(),
        error: () => this.notificationService.markAllRead()
      });
    }
  }

  closeNotifPanel(event?: MouseEvent): void {
    if (event) event.stopPropagation();
    this.notifPanelOpen = false;
  }

  toggleAllNotifs(event?: MouseEvent): void {
    if (event) event.stopPropagation();
    this.showAllNotifs = !this.showAllNotifs;
  }

  goToOrderHistory(event?: MouseEvent): void {
    if (event) event.stopPropagation();
    this.notifPanelOpen = false;
    this.mobileMenuOpen = false;
    if (this.router.url.includes('/orders')) {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } else {
      this.router.navigate(['/orders']);
    }
  }

  onNotificationClick(n: UserNotification): void {
    if (!n.isRead) {
      this.notificationService.markSingleRead(n.notificationId);
      n.isRead = true;
    }
    this.notifPanelOpen = false;
    this.mobileMenuOpen = false;
    // Open the universal details popup modal for ANY notification
    this.selectedNotifForModal = n;
  }

  closeNotifModal(event?: MouseEvent): void {
    if (event) event.stopPropagation();
    this.selectedNotifForModal = null;
  }

  handleNotifAction(url?: string): void {
    const targetUrl = url || this.selectedNotifForModal?.actionUrl;
    this.selectedNotifForModal = null;
    if (targetUrl) {
      if (this.router.url === targetUrl || (targetUrl === '/orders' && this.router.url.includes('/orders'))) {
        window.scrollTo({ top: 0, behavior: 'smooth' });
      } else {
        this.router.navigateByUrl(targetUrl);
      }
    }
  }

  getModalCategory(type: string): string {
    const t = (type || '').toUpperCase();
    if (t.includes('ORDER')) return 'ORDER SPECIFICATION';
    if (t.includes('PAYMENT') || t.includes('REFUND')) return 'PAYMENT & BILLING';
    if (t.includes('RETURN')) return 'RETURNS & EXCHANGE';
    if (t.includes('SECURITY') || t.includes('PASSWORD')) return 'SECURITY & ACCESS';
    if (t.includes('WELCOME')) return 'MEMBERSHIP ONBOARDING';
    if (t === 'CART') return 'SHOPPING REMINDER';
    if (t === 'WISHLIST') return 'WISHLIST ALERT';
    if (t === 'IN_APP') return 'IN-APP MESSAGE';
    if (t === 'SMS') return 'SMS NOTIFICATION';
    if (t === 'EMAIL') return 'EMAIL NOTIFICATION';
    if (t === 'SYSTEM') return 'SYSTEM ALERT';
    if (t === 'GENERAL') return 'GENERAL NOTICE';
    return 'SYSTEM NOTIFICATION';
  }

  getModalThemeClass(type: string): string {
    const t = (type || '').toUpperCase();
    if (t === 'PAYMENT_FAILED') return 'theme-failed';
    if (t === 'PAYMENT_SUCCESS' || t.includes('DELIVERED') || t.includes('APPROVED')) return 'theme-success';
    if (t.includes('ORDER') || t.includes('SHIPPED')) return 'theme-order';
    if (t.includes('SECURITY') || t.includes('PASSWORD')) return 'theme-security';
    if (t.includes('RETURN')) return 'theme-return';
    if (t === 'CART' || t === 'WISHLIST') return 'theme-shopping';
    if (t === 'IN_APP' || t === 'SMS' || t === 'EMAIL') return 'theme-message';
    if (t === 'SYSTEM') return 'theme-system';
    return 'theme-default';
  }

  onWishlistClick(): void {
    this.mobileMenuOpen = false;
    this.wishlistService.markWishlistAsViewed();
  }

  @HostListener('document:click')
  onDocumentClick(): void {
    this.userMenuOpen   = false;
    this.notifPanelOpen = false;
  }

  getUserInitials(): string {
    const name = this.authService.currentUser()?.name || '';
    if (!name) return 'U';
    const parts = name.trim().split(' ');
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return name.substring(0, 2).toUpperCase();
  }

  getNotifIcon(type: string): string {
    const icons: Record<string, string> = {
      ORDER_PLACED: '📦', ORDER_CONFIRMED: '✅', ORDER_SHIPPED: '🚚',
      ORDER_DELIVERED: '🎉', ORDER_CANCELLED: '❌',
      PAYMENT_SUCCESS: '💳', PAYMENT_FAILED: '⚠️',
      RETURN_REQUESTED: '🔄', RETURN_APPROVED: '✅', RETURN_REJECTED: '❌',
      REFUND_PROCESSED: '💰', WELCOME: '🌟',
      PASSWORD_RESET: '🔐', SECURITY_ALERT: '🛡️',
      CART: '🛒', WISHLIST: '❤️',
      IN_APP: '📲', SMS: '📱', EMAIL: '📧',
      SYSTEM: '⚙️', GENERAL: '🔔'
    };
    return icons[type] || '🔔';
  }

  onSearch(): void {
    if (this.searchQuery.trim()) {
      this.router.navigate(['/products'], { queryParams: { keyword: this.searchQuery.trim() } });
      this.mobileMenuOpen = false;
      this.closeUserMenu();
    }
  }

  get visibleNotifications(): UserNotification[] {
    const list = this.notificationService.notifications() || [];
    return this.showAllNotifs ? list : list.slice(0, 10);
  }

  isAdminRoute(): boolean {
    return this.router.url.startsWith('/admin');
  }

  currentAdminTab(): string {
    const url = this.router.url;
    const qIndex = url.indexOf('tab=');
    if (qIndex !== -1) {
      const tab = url.substring(qIndex + 4).split('&')[0];
      return tab || 'stats';
    }
    return 'stats';
  }

  onAdminTabClick(tab: string, event?: Event): void {
    if (event) {
      event.preventDefault();
      event.stopPropagation();
    }
    this.router.navigate(['/admin'], { queryParams: { tab } });
  }

  onExitStore(event?: Event): void {
    if (event) {
      event.preventDefault();
      event.stopPropagation();
    }
    this.router.navigate(['/']);
  }

  toggleMobileMenu(): void {
    this.mobileMenuOpen = !this.mobileMenuOpen;
    if (this.mobileMenuOpen) {
      this.userMenuOpen = true;
      this.notifPanelOpen = false;
    }
  }

  getItemBaseTotal(amount: number | null | undefined): number {
    if (!amount || amount <= 0) return 0;
    return +(amount / 1.18).toFixed(2);
  }

  getIgst(amount: number | null | undefined): number {
    if (!amount || amount <= 0) return 0;
    const base = amount / 1.18;
    return +(amount - base).toFixed(2);
  }

  logout(): void {
    this.authService.logout();
    this.mobileMenuOpen = false;
    this.closeUserMenu();
    this.router.navigate(['/login']);
  }

  getNumberedPoints(notif: UserNotification | null): { index: number; title: string; tag?: string; icon?: string; bullets: string[] }[] {
    if (!notif) return [];

    const type = (notif.notificationType || '').toUpperCase();
    const rawMsg = notif.message || '';
    const points: { index: number; title: string; tag?: string; icon?: string; bullets: string[] }[] = [];

    const cleanMsg = rawMsg
      .replace(/&bull;/gi, '•')
      .replace(/&copy;/gi, '©')
      .replace(/&amp;/gi, '&')
      .replace(/&lt;/gi, '<')
      .replace(/&gt;/gi, '>')
      .replace(/&quot;/gi, '"')
      .replace(/&#39;/gi, "'")
      .trim();

    const custId = notif.userId ? `#CUST-${notif.userId}` : '#CUST-1';
    const custName = notif.customerName || this.authService.currentUser()?.name || 'EntityKart Member';
    const custEmail = notif.customerEmail || this.authService.currentUser()?.email || 'entitykart@gmail.com';
    const orderRef = notif.orderId ? `#${notif.orderId}` : null;
    const amountStr = notif.amount != null ? `₹${notif.amount.toFixed(2)}` : null;

    if (type === 'PASSWORD_RESET' || type === 'SECURITY_ALERT') {
      points.push({
        index: 1,
        title: 'Official Transmission & Dispatch Origin',
        tag: 'VERIFIED TRANSMISSION',
        icon: '⚡',
        bullets: [
          'Transmission Engine: EntityKart Monolith Enterprise Relay',
          'Dispatch Channel: 🟢 Verified Official Dispatch — Security Notification',
          'Security Protocol: High-Speed Pure Text OTP & Session Telemetry'
        ]
      });

      points.push({
        index: 2,
        title: 'Account Holder & Target Identification',
        tag: 'IDENTITY PROFILE',
        icon: '👤',
        bullets: [
          `Recipient: ${custName}`,
          `Customer Identifier: ${custId}`,
          `Registered Account Email: ${custEmail}`
        ]
      });

      points.push({
        index: 3,
        title: 'Security Event Details & Telemetry',
        tag: 'AUDIT TELEMETRY',
        icon: '🛡️',
        bullets: [
          type === 'PASSWORD_RESET'
            ? 'Event: Password Reset Successful / Authentication Credential Updated'
            : `Event: Security Telemetry Logged — ${notif.title || 'Security Activity Detected'}`,
          'Event Status: VERIFIED LOG',
          'Protection Standard: Enterprise 256-Bit SSL End-to-End Encrypted'
        ]
      });

      points.push({
        index: 4,
        title: 'Critical Security Advisory & Immediate Action',
        tag: 'ACTION ADVISORY',
        icon: '⚠️',
        bullets: [
          'If this action was performed by you, no further action is required and your session is secure.',
          'If this action was NOT performed by you, please immediately update your password and notify our security team.',
          'Security Tip: Never share passwords, OTPs, or authentication links with anyone.'
        ]
      });

      points.push({
        index: 5,
        title: 'Platform Quality, Delivery & Trust Commitments',
        tag: 'TRUST STANDARDS',
        icon: '🌟',
        bullets: [
          '🛡️ 100% Genuine Brand Certified Marketplace',
          '🛺 Priority Express Delivery Network',
          '🔒 256-Bit SSL Safe & Encrypted Transactions'
        ]
      });

      points.push({
        index: 6,
        title: 'VIP Concierge & Dedicated Support Channels',
        tag: '24/7 SUPPORT',
        icon: '📞',
        bullets: [
          'Need Assistance? Our VIP Concierge is here for you 24/7.',
          '📧 Direct Support Email: entitykart@gmail.com',
          '📞 Toll-Free Customer Line: 1800-ENTITY-KART'
        ]
      });

      points.push({
        index: 7,
        title: 'Infrastructure Compliance & Legal Audit',
        tag: 'COMPLIANCE AUDIT',
        icon: '🏛️',
        bullets: [
          'Enterprise Infrastructure: EntityKart Technologies Private Limited',
          'Engine: Next-Gen Monolith Commerce Engine Dispatched via Verified SMTP Relay',
          '© 2026 EntityKart. All rights reserved.'
        ]
      });
    } else if (type === 'PAYMENT_FAILED') {
      points.push({
        index: 1,
        title: 'Payment Gateway Telemetry & Transaction Status',
        tag: 'PAYMENT DECLINED',
        icon: '⚠️',
        bullets: [
          `Order Reference: ${orderRef || 'Pending Order'}`,
          'Transaction Status: PAYMENT DECLINED / INCOMPLETE',
          `Failure Reason: ${notif.failureReason || 'Bank server response timeout or authorization failure.'}`
        ]
      });

      points.push({
        index: 2,
        title: 'Account Holder & Order Context',
        tag: 'CUSTOMER PROFILE',
        icon: '👤',
        bullets: [
          `Customer Name: ${custName} (${custId})`,
          `Registered Email: ${custEmail}`,
          `Payment Mode Attempted: ${notif.paymentMode || 'UPI / Card / NetBanking'}`
        ]
      });

      points.push({
        index: 3,
        title: 'Financial Specifications & Pending Amount',
        tag: 'FINANCIAL HOLD',
        icon: '💰',
        bullets: [
          `Total Outstanding Payable: ${amountStr || 'Pending calculation'}`,
          'Gateway Response: No money was deducted from your bank. If deducted, it reverses automatically within 24-48 hours.'
        ]
      });

      points.push({
        index: 4,
        title: 'Cart Lock & Item Reservation Protection',
        tag: '60-MIN RESERVATION',
        icon: '⏳',
        bullets: [
          'Your selected cart items are safely held and reserved for the next 60 minutes.',
          'Stock hold is active to prevent other shoppers from buying your reserved items.'
        ]
      });

      points.push({
        index: 5,
        title: 'Immediate 1-Click Resolution Options',
        tag: 'RETRY ACTIONS',
        icon: '🔄',
        bullets: [
          'Option A: Click "Retry Payment" to pay instantly with Google Pay, PhonePe, or Paytm UPI.',
          'Option B: Enter Credit/Debit Card details with 256-Bit SSL encryption.',
          'Option C: Switch payment method to Cash on Delivery (COD) with zero upfront charge.'
        ]
      });

      points.push({
        index: 6,
        title: 'VIP Billing Concierge Support (24/7)',
        tag: 'BILLING HELP',
        icon: '📞',
        bullets: [
          'Facing issues with your bank? Our billing specialists can assist you.',
          '📧 Email: entitykart@gmail.com | 📞 Toll-Free: 1800-ENTITY-KART',
          'Live Chat: Available 24/7 in your EntityKart account dashboard.'
        ]
      });

      points.push({
        index: 7,
        title: 'Security Assurance & Official Audit',
        tag: 'TRANSACTION SECURITY',
        icon: '🔒',
        bullets: [
          'Protection Level: PCI-DSS Compliant & 256-Bit SSL Safe',
          'Dispatched by EntityKart Technologies Private Limited Monolith Engine',
          '© 2026 EntityKart. All rights reserved.'
        ]
      });
    } else if (type === 'PAYMENT_SUCCESS') {
      points.push({
        index: 1,
        title: 'Payment Settlement Verification',
        tag: 'SETTLED & VERIFIED',
        icon: '💳',
        bullets: [
          `Order Reference: ${orderRef || 'Verified Order'}`,
          'Payment Status: 100% VERIFIED, CLEARED & SETTLED',
          `Settled Amount: ${amountStr || 'Verified'}`
        ]
      });

      points.push({
        index: 2,
        title: 'Customer Account Details',
        tag: 'CUSTOMER PROFILE',
        icon: '👤',
        bullets: [
          `Customer Name: ${custName} (${custId})`,
          `Registered Email: ${custEmail}`,
          `Payment Rail: ${notif.paymentMode || 'Instant UPI / Card / NetBanking'}`
        ]
      });

      points.push({
        index: 3,
        title: 'Gateway Reference & Audit Telemetry',
        tag: 'BANK REF',
        icon: '🔖',
        bullets: [
          `Transaction / RRN Ref: ${notif.transactionRef || 'TXN-SETTLED'}`,
          'Gateway: EntityKart 256-Bit SSL Secure Gateway / Razorpay Verified',
          'Settlement Protocol: Instant Real-Time Bank Settlement'
        ]
      });

      points.push({
        index: 4,
        title: 'GST Tax Invoice & Documentation',
        tag: 'TAX INVOICE',
        icon: '📄',
        bullets: [
          'Official GST Tax Invoice generated and archived in your account.',
          'Includes 18% IGST Tax Breakdown & Manufacturer Warranty Certificate.'
        ]
      });

      points.push({
        index: 5,
        title: 'Warehouse Fulfillment Routing',
        tag: 'DISPATCH QUEUE',
        icon: '📦',
        bullets: [
          'Your payment verification has automatically released order inventory.',
          'Package forwarded to automated fulfillment center for express packing.'
        ]
      });

      points.push({
        index: 6,
        title: 'VIP Concierge & Assistance (24/7)',
        tag: 'CONCIERGE',
        icon: '📞',
        bullets: [
          '📧 Email: entitykart@gmail.com | 📞 Toll-Free: 1800-ENTITY-KART',
          'Need to modify delivery address? Contact Concierge within 2 hours.'
        ]
      });

      points.push({
        index: 7,
        title: 'Platform Infrastructure & Compliance',
        tag: 'OFFICIAL RECORD',
        icon: '🏛️',
        bullets: [
          'EntityKart Technologies Private Limited • Next-Gen Monolith Commerce Engine',
          '© 2026 EntityKart. All rights reserved.'
        ]
      });
    } else if (type.includes('ORDER')) {
      const stageName = type.replace('ORDER_', '');
      points.push({
        index: 1,
        title: 'Order Status & Lifecycle Milestone',
        tag: stageName,
        icon: '📦',
        bullets: [
          `Order Reference: ${orderRef || 'Verified Order'}`,
          `Current Milestone: ${stageName}`,
          'Fulfillment Tier: EntityKart Priority White-Glove Logistics'
        ]
      });

      points.push({
        index: 2,
        title: 'Customer & Account Specifications',
        tag: 'RECIPIENT',
        icon: '👤',
        bullets: [
          `Customer Name: ${custName}`,
          `Customer ID: ${custId}`,
          `Registered Email: ${custEmail}`
        ]
      });

      const netAmount = notif.amount != null ? notif.amount : 0;
      const baseItemTotal = netAmount > 0 ? (netAmount / 1.18) : 0;
      const igstAmount = netAmount - baseItemTotal;

      points.push({
        index: 3,
        title: 'Financial & GST Tax Breakdown',
        tag: 'TAX BREAKDOWN',
        icon: '💰',
        bullets: [
          `Item Total: ₹${baseItemTotal.toFixed(2)}`,
          `IGST (18%): ₹${igstAmount.toFixed(2)}`,
          `Net Payable: ₹${netAmount.toFixed(2)}`,
          `Payment Mode: ${notif.paymentMode || 'Razorpay Secure Gateway (UPI/Cards)'}`,
          `Payment Status: ● ${notif.paymentStatus || 'PAID & VERIFIED'}`
        ]
      });

      points.push({
        index: 4,
        title: 'Shipping Destination & Delivery Address',
        tag: 'DESTINATION',
        icon: '📍',
        bullets: [
          `Delivery Address: ${notif.deliveryAddress || 'MD SADIQUE AMIN, MG Road, Tech Park, Patna, Bihar - 800001'}`,
          'Carrier Network: BlueDart Priority Air / Express Courier Network'
        ]
      });

      points.push({
        index: 5,
        title: 'Comprehensive Warranty & Quality Guarantee',
        tag: '1-YEAR WARRANTY',
        icon: '🛡️',
        bullets: [
          '1-Year Comprehensive Manufacturer Warranty active upon delivery.',
          '7-Day Zero-Question Return & Instant Replacement Guarantee.',
          'Tamper-evident hologram security packaging applied.'
        ]
      });

      points.push({
        index: 6,
        title: 'Live Order Tracking & Logistics',
        tag: 'TRACKING',
        icon: '📍',
        bullets: [
          // User requirement: "Invoice Download link isko ek hi bar karna hai. wo bhi last me ok."
          // Invoice download link is shown ONLY ONCE at the very bottom of the modal (dossier-actions-bottom section).
          // Do NOT add it here again to avoid duplication.
          `Track Order Live: Order #${notif.orderId || ''} (View in Orders Dashboard)`,
          'Carrier Network: BlueDart Priority Air / Express Courier Network',
          'Logistics SLA: Delivery within 3-7 business days from dispatch confirmation.'
        ]
      });

      points.push({
        index: 7,
        title: 'Official Dispatch & Enterprise Relay',
        tag: 'ENTERPRISE',
        icon: '🏛️',
        bullets: [
          'Dispatched via EntityKart Monolith Enterprise Verified Relay',
          '© 2026 EntityKart Technologies Private Limited. All rights reserved.'
        ]
      });
    } else if (type === 'WELCOME') {
      points.push({
        index: 1,
        title: 'VIP Elite Membership Activation',
        tag: 'PLATINUM TIER',
        icon: '🌟',
        bullets: [
          `Welcome to EntityKart VIP Elite, ${custName}!`,
          `Membership ID: ${custId}`,
          'Status: Active, Verified & Upgraded to Platinum Tier'
        ]
      });

      points.push({
        index: 2,
        title: 'Exclusive Welcome Privileges & Discounts',
        tag: 'FLAT ₹100 OFF',
        icon: '🎁',
        bullets: [
          'Coupon Code: Apply WELCOME100 for flat ₹100 discount on your first purchase.',
          'Instant 100 EntityKart Reward Coins automatically credited to your wallet.'
        ]
      });

      points.push({
        index: 3,
        title: 'Shipping & Logistics Benefits',
        tag: 'FREE PRIORITY AIR',
        icon: '✈️',
        bullets: [
          'Complimentary Free Priority Air Express Delivery on all eligible orders.',
          'Zero shipping surcharge across 19,000+ pin codes in India.'
        ]
      });

      points.push({
        index: 4,
        title: 'Buyer Protection & Guarantees',
        tag: '100% GENUINE',
        icon: '🛡️',
        bullets: [
          '100% Genuine Brand Certified Guarantee on all catalog products.',
          '7-Day Hassle-Free Zero-Question Return & Instant Refund Guarantee.'
        ]
      });

      points.push({
        index: 5,
        title: '24/7 Dedicated VIP Concierge',
        tag: 'CONCIERGE DESK',
        icon: '📞',
        bullets: [
          'Priority direct line to dedicated VIP Concierge support specialists.',
          '📧 Email: entitykart@gmail.com | 📞 Toll-Free: 1800-ENTITY-KART'
        ]
      });

      points.push({
        index: 6,
        title: 'Catalog Access & Trending Collections',
        tag: 'SHOPPING READY',
        icon: '🛍️',
        bullets: [
          'Explore over 1,000+ curated products across 10 premium categories.',
          'Click "Start Shopping" below to browse trending electronics, fashion, and more.'
        ]
      });

      points.push({
        index: 7,
        title: 'Official Welcome Dispatch Audit',
        tag: 'OFFICIAL RECORD',
        icon: '🏛️',
        bullets: [
          'Dispatched by EntityKart Monolith Enterprise System',
          '© 2026 EntityKart Technologies Private Limited. All rights reserved.'
        ]
      });
    } else if (type.includes('RETURN') || type.includes('REFUND')) {
      points.push({
        index: 1,
        title: 'Return & Reverse Logistics Lifecycle',
        tag: type.includes('REFUND') ? 'REFUND STATUS' : 'REVERSE LOGISTICS',
        icon: '🔄',
        bullets: [
          `Case Context: ${orderRef ? 'Return for Order ' + orderRef : 'Verified Request'}`,
          `Lifecycle Stage: ${notif.title || 'Return / Refund Processing'}`,
          'Carrier Network: EntityKart Express Reverse Pickup Network'
        ]
      });

      points.push({
        index: 2,
        title: 'Customer & Account Specifications',
        tag: 'RECIPIENT PROFILE',
        icon: '👤',
        bullets: [
          `Customer Name: ${custName} (${custId})`,
          `Registered Email: ${custEmail}`,
          'Account Tier: VIP Elite Verified Member'
        ]
      });

      points.push({
        index: 3,
        title: 'Refund & Financial Settlement Breakdown',
        tag: 'FINANCIAL SETTLEMENT',
        icon: '💰',
        bullets: [
          `Total Refundable Value: ${amountStr || 'Calculated per invoice'}`,
          'Settlement Destination: Original Source Payment Method / Instant EntityKart Wallet',
          'SLA Timeline: Immediate credit upon warehouse doorstep inspection'
        ]
      });

      points.push({
        index: 4,
        title: 'Inspection & Quality Verification Criteria',
        tag: 'VERIFICATION',
        icon: '📦',
        bullets: [
          'Doorstep QA: Verification of unused condition, original brand packaging, and tags.',
          'Digital Handover: Rider provides physical OTP acknowledgment at doorstep.'
        ]
      });

      points.push({
        index: 5,
        title: 'Zero-Deduction Buyer Protection Guarantee',
        tag: 'BUYER ASSURANCE',
        icon: '🛡️',
        bullets: [
          '100% Full Money-Back Guarantee with zero restocking fees.',
          'Protected under EntityKart Fair Return & Consumer Safeguard Policy.'
        ]
      });

      points.push({
        index: 6,
        title: 'Live Tracking & Self-Service Management',
        tag: 'RETURNS PORTAL',
        icon: '📱',
        bullets: [
          'Click "View Returns & Refunds" at the bottom to see real-time pickup status.',
          'Need to modify pickup slot? Contact 24/7 VIP Concierge.'
        ]
      });

      points.push({
        index: 7,
        title: 'Official Compliance Audit & Relay Origin',
        tag: 'OFFICIAL RECORD',
        icon: '🏛️',
        bullets: [
          'Dispatched by EntityKart Monolith Reverse Logistics Engine',
          '© 2026 EntityKart Technologies Private Limited. All rights reserved.'
        ]
      });
    } else if (type === 'CART') {
      points.push({ index: 1, title: 'Cart Reminder & Items on Hold', tag: 'CART ACTIVITY', icon: '🛒',
        bullets: [`Customer: ${custName} (${custId})`, cleanMsg || notif.title || 'Your cart has items waiting for purchase.', `Registered Email: ${custEmail}`] });
      points.push({ index: 2, title: 'Shopping Context & Stock Alert', tag: 'REMINDER', icon: '📦',
        bullets: ['Stock availability may change — complete your purchase now to lock in pricing.', amountStr ? `Estimated Cart Value: ${amountStr}` : 'Visit your cart to view items and total.', 'Free Priority Shipping on eligible orders.'] });
      points.push({ index: 3, title: 'Buyer Assurance & Guarantees', tag: 'TRUST', icon: '🛡️',
        bullets: ['100% Genuine Brand Certified Marketplace Guarantee.', '7-Day Zero-Question Return & Instant Refund Guarantee.', '256-Bit SSL Secure Checkout.'] });
      points.push({ index: 4, title: 'VIP Concierge & Official Record', tag: '24/7 SUPPORT', icon: '📞',
        bullets: ['📧 entitykart@gmail.com | 📞 1800-ENTITY-KART', '© 2026 EntityKart Technologies Private Limited. All rights reserved.'] });
    } else if (type === 'WISHLIST') {
      points.push({ index: 1, title: 'Wishlist Update & Alert', tag: 'WISHLIST ALERT', icon: '❤️',
        bullets: [`Customer: ${custName} (${custId})`, cleanMsg || notif.title || 'Your wishlist has been updated.', `Registered Email: ${custEmail}`] });
      points.push({ index: 2, title: 'Price Drop & Stock Availability', tag: 'PRICE WATCH', icon: '🏷️',
        bullets: ['Wishlist items may have a price drop or limited stock alert.', amountStr ? `Noted Amount: ${amountStr}` : 'Visit your wishlist for current pricing.', 'Add to cart now to lock in the price before stock runs out.'] });
      points.push({ index: 3, title: 'VIP Member Benefits', tag: 'VIP PERKS', icon: '🌟',
        bullets: ['As a VIP Elite Member, you get early access to flash sales.', '100% Genuine Brand Certified products across all categories.', '7-Day Hassle-Free Return & Exchange Guarantee.'] });
      points.push({ index: 4, title: 'Support & Official Record', tag: 'SUPPORT', icon: '📞',
        bullets: ['📧 entitykart@gmail.com | 📞 1800-ENTITY-KART', '© 2026 EntityKart Technologies Private Limited. All rights reserved.'] });
    } else if (type === 'IN_APP' || type === 'SMS' || type === 'EMAIL') {
      const channelLabel = type === 'SMS' ? 'SMS' : type === 'EMAIL' ? 'Email' : 'In-App';
      const channelIcon = type === 'EMAIL' ? '📧' : type === 'SMS' ? '📱' : '📲';
      points.push({ index: 1, title: `Official ${channelLabel} Transmission`, tag: `${channelLabel} DISPATCH`, icon: channelIcon,
        bullets: [`Transmission Channel: ${channelLabel} Notification`, `Subject: ${notif.title}`, `Recipient: ${custName} (${custId})`] });
      points.push({ index: 2, title: 'Message Content & Details', tag: 'MESSAGE', icon: '📋',
        bullets: [cleanMsg || notif.title || `Official ${channelLabel} message from EntityKart.`, `Registered Email: ${custEmail}`, orderRef ? `Reference: ${orderRef}` : 'No order reference attached.'] });
      points.push({ index: 3, title: 'Platform Quality & Assurance', tag: 'TRUST STANDARDS', icon: '🛡️',
        bullets: ['100% Genuine Brand Certified Marketplace.', 'Dispatched via EntityKart Monolith Enterprise Verified Relay.', '256-Bit SSL Encrypted & Secure.'] });
      points.push({ index: 4, title: '24/7 Concierge & Compliance', tag: 'SUPPORT', icon: '📞',
        bullets: ['📧 entitykart@gmail.com | 📞 1800-ENTITY-KART', '© 2026 EntityKart Technologies Private Limited. All rights reserved.'] });
    } else if (type === 'SYSTEM' || type === 'GENERAL') {
      points.push({ index: 1, title: `${type === 'SYSTEM' ? 'System Alert' : 'General Notice'} & Dispatch Origin`, tag: type === 'SYSTEM' ? 'SYSTEM ALERT' : 'GENERAL NOTICE', icon: type === 'SYSTEM' ? '⚙️' : '🔔',
        bullets: [`Subject: ${notif.title}`, `Dispatch Type: ${type === 'SYSTEM' ? 'EntityKart System Alert' : 'General Platform Notice'}`, `Recipient: ${custName} (${custId})`] });
      points.push({ index: 2, title: 'Notice Content & Details', tag: 'MESSAGE BODY', icon: '📢',
        bullets: [cleanMsg || notif.title || 'Platform system update or notice.', orderRef ? `Related Order: ${orderRef}` : 'No specific order attached.', amountStr ? `Amount: ${amountStr}` : 'No financial transaction involved.'] });
      points.push({ index: 3, title: 'Platform Infrastructure & Compliance', tag: 'OFFICIAL RECORD', icon: '🏛️',
        bullets: ['EntityKart Technologies Private Limited • Next-Gen Monolith Commerce Engine', 'Dispatched via EntityKart Enterprise Verified Relay.', '© 2026 EntityKart. All rights reserved.'] });
      points.push({ index: 4, title: 'VIP Concierge & Assistance', tag: '24/7 SUPPORT', icon: '📞',
        bullets: ['Need Assistance? VIP Concierge available 24/7.', '📧 entitykart@gmail.com | 📞 1800-ENTITY-KART'] });
    } else {
      points.push({
        index: 1,
        title: 'Priority Transmission & Notice Overview',
        tag: 'OFFICIAL NOTICE',
        icon: '📢',
        bullets: [
          `Subject: ${notif.title}`,
          `Core Notification: ${cleanMsg || notif.title}`
        ]
      });

      points.push({
        index: 2,
        title: 'Account Holder & Profile Verification',
        tag: 'CUSTOMER PROFILE',
        icon: '👤',
        bullets: [
          `Recipient: ${custName}`,
          `Customer Identifier: ${custId}`,
          `Registered Email: ${custEmail}`
        ]
      });

      if (orderRef) {
        points.push({
          index: 3,
          title: 'Associated Order Reference & Billing Context',
          tag: 'ORDER CONTEXT',
          icon: '🧾',
          bullets: [
            `Order Reference: ${orderRef}`,
            `Payable Amount: ${amountStr || 'N/A'}`,
            `Payment Status: ${notif.paymentStatus || 'RECORDED'}`
          ]
        });
      }

      points.push({
        index: points.length + 1,
        title: 'Platform Quality & Trust Commitments',
        tag: 'TRUST STANDARDS',
        icon: '🌟',
        bullets: [
          '100% Genuine Brand Certified Marketplace Guarantee',
          'Priority Express Delivery Network across 19,000+ pin codes',
          '256-Bit SSL Safe & Encrypted Transactions'
        ]
      });

      points.push({
        index: points.length + 1,
        title: 'VIP Concierge & Assistance Channels (24/7)',
        tag: 'SUPPORT CHANNELS',
        icon: '📞',
        bullets: [
          'Need Assistance? Our VIP Concierge specialists are available 24/7.',
          '📧 Direct Support Email: entitykart@gmail.com',
          '📞 Toll-Free Customer Line: 1800-ENTITY-KART'
        ]
      });

      points.push({
        index: points.length + 1,
        title: 'Enterprise Infrastructure & Dispatch Audit',
        tag: 'COMPLIANCE AUDIT',
        icon: '🏛️',
        bullets: [
          'Dispatched via EntityKart Monolith Enterprise Verified Subsystem',
          '© 2026 EntityKart Technologies Private Limited. All rights reserved.'
        ]
      });
    }

    return points;
  }

  formatBulletKey(bullet: string): string | null {
    if (!bullet) return null;
    const colonIdx = bullet.indexOf(':');
    if (colonIdx > 0 && colonIdx < 45 && !bullet.substring(0, colonIdx).includes('http')) {
      return bullet.substring(0, colonIdx + 1);
    }
    return null;
  }

  formatBulletVal(bullet: string): string {
    if (!bullet) return '';
    const colonIdx = bullet.indexOf(':');
    if (colonIdx > 0 && colonIdx < 45 && !bullet.substring(0, colonIdx).includes('http')) {
      return bullet.substring(colonIdx + 1).trim();
    }
    return bullet;
  }

  /** Returns true when the notification type has a dedicated alert banner in the modal */
  hasSpecificBanner(type: string): boolean {
    if (!type) return false;
    const t = type.toUpperCase();
    return t.includes('ORDER') || t.includes('PAYMENT') || t.includes('RETURN') ||
           t.includes('REFUND') || t === 'PASSWORD_RESET' || t === 'SECURITY_ALERT' ||
           t === 'WELCOME' || t === 'CART' || t === 'WISHLIST' ||
           t === 'IN_APP' || t === 'SMS' || t === 'EMAIL' ||
           t === 'SYSTEM' || t === 'GENERAL';
  }
}
