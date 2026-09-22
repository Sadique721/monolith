import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, ActivatedRoute, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ProductService } from '../../services/product.service';
import { CartService } from '../../services/cart.service';
import { WishlistService } from '../../services/wishlist.service';
import { ReviewService } from '../../services/review.service';
import { AuthService } from '../../services/auth.service';
import { OrderService } from '../../services/order.service';
import { UserService } from '../../services/user.service';
import { PaymentService } from '../../services/payment.service';
import { NotificationService } from '../../services/notification.service';
import { Product } from '../../models/product.model';
import { Review } from '../../models/review.model';
import { Address } from '../../models/user.model';

@Component({
  selector: 'app-product-detail',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './product-detail.component.html',
  styleUrls: ['./product-detail.component.css']
})
export class ProductDetailComponent implements OnInit {
  productService = inject(ProductService);
  cartService = inject(CartService);
  wishlistService = inject(WishlistService);
  reviewService = inject(ReviewService);
  authService = inject(AuthService);
  orderService = inject(OrderService);
  userService = inject(UserService);
  paymentService = inject(PaymentService);
  notificationService = inject(NotificationService);
  route = inject(ActivatedRoute);
  router = inject(Router);

  product: Product | null = null;
  reviews: Review[] = [];
  quantity = 1;
  loading = true;
  errorMsg = '';
  toastMessage = '';

  // Multi-image gallery & variant states
  selectedImageUrl = '';
  selectedVariant: any = null;

  // Pincode serviceability
  pincodeInput = '';
  checkingPincode = false;
  pincodeResult: any = null;

  // Direct Purchase (⚡ Buy Now) State
  showBuyNowModal = false;
  addresses: Address[] = [];
  selectedAddressId: number | null = null;
  buyNowPaymentMethod: 'COD' | 'CARD' | 'UPI' | 'RAZORPAY' = 'COD';
  buyNowCouponCode = '';
  couponDiscount = 0;
  couponApplied = false;
  couponError = '';
  submittingBuyNow = false;
  showNewAddressForm = false;
  newAddress: Address = {
    fullName: '',
    phone: '',
    streetAddress: '',
    city: '',
    state: '',
    zipCode: '',
    isDefault: true
  };

  // Payment Modals & State for Buy Now
  showCardModal = false;
  showUpiModal = false;
  processingCard = false;
  processingRazorpay = false;
  cardError = '';
  upiUtrNumber = '';

  // Authorize.Net Card Data
  cardData = {
    cardNumber: '',
    cardHolder: '',
    expiryMonth: '12',
    expiryYear: '2028',
    cvv: ''
  };

  // New review form
  newRating = 5;
  newComment = '';
  submittingReview = false;

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const id = params.get('productId');
      if (id) {
        this.loadProduct(+id);
        this.loadReviews(+id);
      }
    });
  }

  loadProduct(id: number): void {
    this.loading = true;
    this.productService.getProductById(id).subscribe({
      next: (prod) => {
        this.product = prod;
        this.selectedImageUrl = prod.mainImageURL || (prod.images && prod.images.length > 0 ? prod.images[0].imageUrl : '');
        if (prod.variants && prod.variants.length > 0) {
          this.selectedVariant = prod.variants[0];
        }
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.errorMsg = 'Product not found in database.';
      }
    });
  }

  selectImage(url: string): void {
    if (url) this.selectedImageUrl = url;
  }

  selectVariant(variant: any): void {
    this.selectedVariant = variant;
    if (variant.imageUrl) {
      this.selectedImageUrl = variant.imageUrl;
    }
  }

  checkPincode(): void {
    const pin = this.pincodeInput ? this.pincodeInput.trim() : '';
    if (!pin || pin.length !== 6) {
      this.showToast('Please enter a valid 6-digit Indian PIN code', true);
      return;
    }
    this.checkingPincode = true;
    this.productService.checkPincode(pin).subscribe({
      next: (res) => {
        this.checkingPincode = false;
        this.pincodeResult = res;
      },
      error: () => {
        this.checkingPincode = false;
        this.pincodeResult = {
          serviceable: false,
          message: 'Unable to verify pincode at this moment.'
        };
      }
    });
  }

  loadReviews(productId: number): void {
    this.reviewService.getProductReviews(productId).subscribe({
      next: (res: any) => {
        const list = Array.isArray(res) ? res : (res?.content || []);
        // Map backend field names to display aliases
        this.reviews = list.map((r: any) => ({
          ...r,
          userId: r.customerId,
          userName: r.customerName
        }));
      },
      error: () => this.reviews = []
    });
  }

  addToCart(): void {
    if (!this.product) return;
    const effectivePrice = this.product.price + (this.selectedVariant?.priceDelta || 0);
    const displayName = this.selectedVariant
      ? `${this.product.productName} (${this.selectedVariant.variantValue})`
      : this.product.productName;
    const displayImg = this.selectedImageUrl || this.product.mainImageURL;

    this.cartService.addToCart(this.product.productId, this.quantity, effectivePrice, displayName, displayImg).subscribe({
      next: () => this.showToast(`Added ${this.quantity} item(s) to cart!`),
      error: () => this.showToast('Failed to add to cart', true)
    });
  }

  toggleWishlist(): void {
    if (!this.product) return;
    this.wishlistService.toggleWishlist(this.product.productId).subscribe({
      next: () => this.showToast('Wishlist updated!'),
      error: () => this.showToast('Please sign in to save wishlist', true)
    });
  }

  submitReview(): void {
    if (!this.product || !this.newComment.trim()) return;
    this.submittingReview = true;

    this.reviewService.addReview({
      productId: this.product.productId,
      rating: this.newRating,
      comment: this.newComment.trim()
    }).subscribe({
      next: (rev) => {
        this.submittingReview = false;
        const currentUserName = this.authService.currentUser()?.name;
        this.reviews.unshift({
          ...rev,
          customerName: rev.customerName || currentUserName,
          userName: rev.userName || rev.customerName || currentUserName || 'You'
        });
        this.newComment = '';
        this.newRating = 5;
        this.showToast('Review submitted successfully!');
      },
      error: (err) => {
        this.submittingReview = false;
        this.showToast(err.error?.message || 'Could not submit review', true);
      }
    });
  }

  // Direct Purchase (⚡ Buy Now) Handlers
  openBuyNowModal(): void {
    if (!this.authService.isLoggedIn()) {
      this.showToast('Please sign in to buy products directly', true);
      this.router.navigate(['/login'], { queryParams: { returnUrl: `/products/${this.product?.productId}` } });
      return;
    }

    if (!this.product?.productId) return;

    this.router.navigate(['/checkout'], {
      queryParams: {
        buyNowProductId: this.product.productId,
        qty: this.quantity
      }
    });
  }

  closeBuyNowModal(): void {
    this.showBuyNowModal = false;
  }

  applyBuyNowCoupon(): void {
    const code = this.buyNowCouponCode.trim().toUpperCase();
    if (!code) {
      this.couponError = 'Please enter a coupon code';
      return;
    }

    const subtotal = this.buyNowSubtotal;
    if (code === 'SAVE10') {
      this.couponDiscount = Math.round(subtotal * 0.10);
      this.couponApplied = true;
      this.couponError = '';
      this.showToast('🎉 Coupon SAVE10 applied: 10% OFF!');
    } else if (code === 'FLAT100') {
      this.couponDiscount = Math.min(100, subtotal);
      this.couponApplied = true;
      this.couponError = '';
      this.showToast('🎉 Coupon FLAT100 applied: ₹100 OFF!');
    } else if (code === 'ENTITYKART20') {
      this.couponDiscount = Math.min(500, Math.round(subtotal * 0.20));
      this.couponApplied = true;
      this.couponError = '';
      this.showToast('🎉 Coupon ENTITYKART20 applied: 20% OFF!');
    } else {
      this.couponError = 'Invalid coupon. Available codes: SAVE10, FLAT100, ENTITYKART20';
      this.couponDiscount = 0;
      this.couponApplied = false;
    }
  }

  get buyNowSubtotal(): number {
    return (this.product?.price || 0) * this.quantity;
  }

  get buyNowTotal(): number {
    return Math.max(0, this.buyNowSubtotal - this.couponDiscount);
  }

  saveNewAddress(): void {
    if (!this.newAddress.fullName || !this.newAddress.phone ||
        !this.newAddress.streetAddress || !this.newAddress.city ||
        !this.newAddress.state || !this.newAddress.zipCode) {
      this.showToast('Please fill all required address fields', true);
      return;
    }

    this.userService.addAddress(this.newAddress).subscribe({
      next: (saved: any) => {
        this.userService.getAddresses().subscribe({
          next: (addrs) => {
            this.addresses = addrs || [];
            if (saved?.id) this.selectedAddressId = saved.id;
            else if (this.addresses.length > 0) this.selectedAddressId = this.addresses[this.addresses.length - 1].id!;
            this.showNewAddressForm = false;
            this.newAddress = { fullName: '', phone: '', streetAddress: '', city: '', state: '', zipCode: '', isDefault: true };
            this.showToast('New shipping address saved!');
          }
        });
      },
      error: () => this.showToast('Failed to save address', true)
    });
  }

  selectPaymentMethod(method: 'COD' | 'CARD' | 'UPI' | 'RAZORPAY'): void {
    this.buyNowPaymentMethod = method;
    if (method === 'CARD') {
      this.cardError = '';
    }
  }

  autofillTestCard(): void {
    this.cardData.cardNumber = '4111 1111 1111 1111'; // Authorize.Net sandbox VISA
    this.cardData.cardHolder = this.authService.currentUser()?.name || 'Test User';
    this.cardData.expiryMonth = '12';
    this.cardData.expiryYear = '2028';
    this.cardData.cvv = '123';
    this.cardError = '';
    this.showToast('⚡ Sandbox Test Card (VISA 4111...) filled! Authorize.Net test card.');
  }

  get formattedCardNumber(): string {
    if (!this.cardData.cardNumber) return '•••• •••• •••• ••••';
    const clean = this.cardData.cardNumber.replace(/\s+/g, '');
    const parts = clean.match(/.{1,4}/g);
    return parts ? parts.join(' ') : clean;
  }

  formatCardInput(event: any): void {
    let val = event.target.value.replace(/\D/g, '').substring(0, 16);
    const parts = val.match(/.{1,4}/g);
    this.cardData.cardNumber = parts ? parts.join(' ') : val;
  }

  copyToClipboard(text: string, label: string): void {
    if (navigator.clipboard) {
      navigator.clipboard.writeText(text).then(() => {
        this.showToast(`✅ ${label} "${text}" copied!`);
      }).catch(() => {
        this.showToast(`📋 ${label}: ${text}`);
      });
    } else {
      this.showToast(`📋 ${label}: ${text}`);
    }
  }

  loadRazorpayScript(): Promise<void> {
    return new Promise((resolve, reject) => {
      if ((window as any).Razorpay) {
        resolve();
        return;
      }
      const script = document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.async = true;
      script.onload = () => resolve();
      script.onerror = () => reject(new Error('Failed to load Razorpay SDK'));
      document.body.appendChild(script);
    });
  }

  executeBuyNow(): void {
    if (!this.product) return;

    if (!this.selectedAddressId) {
      this.showToast('Please select or add a delivery address to continue', true);
      return;
    }

    const currentUser = this.authService.currentUser();
    if (!currentUser || !currentUser.id) {
      this.showToast('Please sign in to complete purchase', true);
      return;
    }

    if (this.buyNowPaymentMethod === 'CARD') {
      this.showCardModal = true;
      return;
    }

    if (this.buyNowPaymentMethod === 'UPI') {
      this.showUpiModal = true;
      return;
    }

    if (this.buyNowPaymentMethod === 'RAZORPAY') {
      this.launchBuyNowRazorpayCheckout();
      return;
    }

    // Default: Cash on Delivery
    this.placeDirectCodOrder();
  }

  placeDirectCodOrder(): void {
    this.submittingBuyNow = true;

    this.orderService.buyNow({
      productId: this.product!.productId,
      quantity: this.quantity,
      addressId: this.selectedAddressId!,
      paymentMethod: 'COD',
      couponCode: this.couponApplied ? this.buyNowCouponCode.trim().toUpperCase() : undefined
    }).subscribe({
      next: (order: any) => {
        this.submittingBuyNow = false;
        this.showBuyNowModal = false;
        this.notificationService.loadNotifications().subscribe({ error: () => {} });
        this.showToast(`🎉 Order #${order.orderId || order.id || ''} placed directly with Cash on Delivery! Your cart items remain saved.`);
        this.router.navigate(['/orders']);
      },
      error: (err) => {
        this.submittingBuyNow = false;
        this.showToast(err.error?.message || 'Direct purchase failed. Please check stock and address.', true);
      }
    });
  }

  submitBuyNowCardPayment(): void {
    const rawCard = this.cardData.cardNumber.replace(/\s+/g, '');
    if (!rawCard || rawCard.length < 13) {
      this.cardError = 'Please enter a valid card number.';
      return;
    }
    if (!this.cardData.cvv || this.cardData.cvv.length < 3) {
      this.cardError = 'Please enter a valid 3 or 4 digit CVV.';
      return;
    }

    this.processingCard = true;
    this.cardError = '';

    // Step 1: Create direct order in PENDING_PAYMENT state
    this.orderService.buyNow({
      productId: this.product!.productId,
      quantity: this.quantity,
      addressId: this.selectedAddressId!,
      paymentMethod: 'CARD',
      couponCode: this.couponApplied ? this.buyNowCouponCode.trim().toUpperCase() : undefined
    }).subscribe({
      next: (orderRes: any) => {
        const orderId = orderRes.orderId || orderRes.id;
        const totalAmount = orderRes.totalAmount || this.buyNowTotal;

        // Step 2: Charge card via Authorize.Net
        this.paymentService.processCardPayment({
          orderId: orderId,
          amount: totalAmount,
          paymentMode: 'CARD',
          cardNumber: rawCard,
          expiryMonth: this.cardData.expiryMonth,
          expiryYear: this.cardData.expiryYear,
          cvv: this.cardData.cvv,
          customerEmail: this.authService.currentUser()?.email,
          customerName: this.cardData.cardHolder || this.authService.currentUser()?.name
        }).subscribe({
          next: () => {
            this.processingCard = false;
            this.showCardModal = false;
            this.showBuyNowModal = false;
            this.notificationService.loadNotifications().subscribe({ error: () => {} });
            this.showToast(`🎉 Payment Approved via Authorize.Net! Direct order #${orderId} confirmed.`);
            this.router.navigate(['/orders']);
          },
          error: (payErr: any) => {
            this.processingCard = false;
            this.cardError = payErr.error?.message || 'Card payment declined. Please check your card details and try again.';
            this.showToast('❌ ' + this.cardError, true);
          }
        });
      },
      error: (orderErr: any) => {
        this.processingCard = false;
        this.cardError = orderErr.error?.message || 'Failed to initialize direct order. Please try again.';
        this.showToast('❌ ' + this.cardError, true);
      }
    });
  }

  confirmBuyNowUpiPayment(): void {
    this.submittingBuyNow = true;

    this.orderService.buyNow({
      productId: this.product!.productId,
      quantity: this.quantity,
      addressId: this.selectedAddressId!,
      paymentMethod: 'UPI',
      couponCode: this.couponApplied ? this.buyNowCouponCode.trim().toUpperCase() : undefined
    }).subscribe({
      next: (order: any) => {
        this.submittingBuyNow = false;
        this.showUpiModal = false;
        this.showBuyNowModal = false;
        this.notificationService.loadNotifications().subscribe({ error: () => {} });
        this.showToast(`🎉 Direct order #${order.orderId || order.id || ''} placed via UPI! Payment verification underway.`);
        this.router.navigate(['/orders']);
      },
      error: (err) => {
        this.submittingBuyNow = false;
        this.showToast(err.error?.message || 'Direct purchase failed. Please check stock and address.', true);
      }
    });
  }

  launchBuyNowRazorpayCheckout(): void {
    if (!this.product || !this.selectedAddressId) return;
    this.processingRazorpay = true;

    // Step 1: Create direct order with RAZORPAY in PENDING_PAYMENT state
    this.orderService.buyNow({
      productId: this.product.productId,
      quantity: this.quantity,
      addressId: this.selectedAddressId,
      paymentMethod: 'RAZORPAY',
      couponCode: this.couponApplied ? this.buyNowCouponCode.trim().toUpperCase() : undefined
    }).subscribe({
      next: (orderRes: any) => {
        const orderId = orderRes.orderId || orderRes.id;
        const totalAmount = orderRes.totalAmount || this.buyNowTotal;

        // Step 2: Create Razorpay order on backend
        this.paymentService.createRazorpayOrder(orderId, totalAmount, 'INR').subscribe({
          next: (rzpOrder) => {
            this.loadRazorpayScript().then(() => {
              const currentUser = this.authService.currentUser();
              const options: any = {
                key: rzpOrder.keyId || 'rzp_test_TZszxkeb5GY4IH',
                amount: rzpOrder.amount,
                currency: rzpOrder.currency || 'INR',
                name: 'EntityKart',
                description: `Direct Purchase #${orderId} Payment`,
                image: '/images/logo.jpg',
                order_id: rzpOrder.id,
                handler: (response: any) => {
                  this.paymentService.verifyRazorpayPayment({
                    orderId: orderId,
                    amount: totalAmount,
                    razorpayOrderId: response.razorpay_order_id,
                    razorpayPaymentId: response.razorpay_payment_id,
                    razorpaySignature: response.razorpay_signature,
                    customerEmail: currentUser?.email,
                    customerName: currentUser?.name
                  }).subscribe({
                    next: () => {
                      this.processingRazorpay = false;
                      this.showBuyNowModal = false;
                      this.notificationService.loadNotifications().subscribe({ error: () => {} });
                      this.showToast(`🎉 Razorpay Payment Verified! Direct order #${orderId} confirmed.`);
                      this.router.navigate(['/orders']);
                    },
                    error: () => {
                      this.processingRazorpay = false;
                      this.showBuyNowModal = false;
                      this.showToast('Payment verification failed. Please check your orders.', true);
                      this.router.navigate(['/orders']);
                    }
                  });
                },
                prefill: {
                  name: currentUser?.name || 'Customer',
                  email: currentUser?.email || 'customer@entitykart.com',
                  contact: currentUser?.contactNum || '9318302850'
                },
                theme: { color: '#6366f1' },
                modal: {
                  ondismiss: () => {
                    this.processingRazorpay = false;
                    this.showToast('Razorpay checkout closed.', true);
                  }
                }
              };

              const rzp = new (window as any).Razorpay(options);
              rzp.open();
            }).catch(() => {
              this.processingRazorpay = false;
              this.showToast('Failed to load Razorpay checkout SDK', true);
            });
          },
          error: (err) => {
            this.processingRazorpay = false;
            this.showToast(err.error?.message || 'Failed to initialize Razorpay order', true);
          }
        });
      },
      error: (err) => {
        this.processingRazorpay = false;
        this.showToast(err.error?.message || 'Failed to create order for Razorpay', true);
      }
    });
  }

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    setTimeout(() => this.toastMessage = '', 3500);
  }
}
