import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CartService } from '../../services/cart.service';
import { UserService } from '../../services/user.service';
import { OrderService } from '../../services/order.service';
import { AuthService } from '../../services/auth.service';
import { PaymentService } from '../../services/payment.service';
import { ProductService } from '../../services/product.service';
import { NotificationService } from '../../services/notification.service';
import { Cart } from '../../models/cart.model';
import { Address } from '../../models/user.model';

@Component({
  selector: 'app-checkout',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './checkout.component.html',
  styleUrls: ['./checkout.component.css']
})
export class CheckoutComponent implements OnInit {
  cartService = inject(CartService);
  userService = inject(UserService);
  orderService = inject(OrderService);
  authService = inject(AuthService);
  paymentService = inject(PaymentService);
  productService = inject(ProductService);
  notificationService = inject(NotificationService);
  router = inject(Router);
  route = inject(ActivatedRoute);

  cart: Cart | null = null;
  addresses: Address[] = [];
  selectedAddressId: number | null = null;
  selectedProductIds: number[] = [];

  // Direct Buy Now Mode
  isBuyNow = false;
  buyNowProductId: number | null = null;
  buyNowQty = 1;
  
  // 4 Payment Methods
  paymentMethod: 'COD' | 'CARD' | 'UPI' | 'RAZORPAY' = 'COD';
  couponCode = '';
  upiUtrNumber = '';

  loading = true;
  submittingOrder = false;
  showAddAddressModal = false;

  // Modals for Payment
  showCardModal = false;
  showUpiModal = false;
  showRazorpayModal = false;
  processingCard = false;
  processingRazorpay = false;
  cardError = '';

  // Native Razorpay Modal State
  rzpCreatedOrderId: number | null = null;
  rzpApiOrderId = '';
  rzpAmount = 0;
  rzpSelectedTab: 'UPI' | 'CARD' | 'NETBANKING' = 'UPI';
  rzpSelectedUpiApp = 'gpay';
  rzpUpiId = 'success@razorpay';
  rzpProcessingPayment = false;

  // Razorpay Test / Autofill Presets State
  rzpSelectedTestCardType: 'visa' | 'mastercard' | 'rupay' = 'visa';
  rzpCardData = {
    cardNumber: '4111 1111 1111 1111',
    cardHolder: 'MD SADIQUE AMIN',
    expiryMonth: '12',
    expiryYear: '2030',
    cvv: '123'
  };
  rzpSelectedBank = 'HDFC Bank';

  // Authorize.Net Card Data
  cardData = {
    cardNumber: '',
    cardHolder: '',
    expiryMonth: '12',
    expiryYear: '2028',
    cvv: ''
  };

  // New Address form
  newAddress: Address = {
    fullName: '',
    phone: '',
    streetAddress: '',
    city: '',
    state: '',
    zipCode: '',
    isDefault: true
  };

  toastMessage = '';
  toastIsError = false;
  showAddressError = false;

  ngOnInit(): void {
    const rawBuyNowId = this.route.snapshot.queryParams['buyNowProductId'];
    const rawQty = this.route.snapshot.queryParams['qty'];
    if (rawBuyNowId) {
      const pid = parseInt(rawBuyNowId.toString().trim(), 10);
      if (!isNaN(pid) && pid > 0) {
        this.isBuyNow = true;
        this.buyNowProductId = pid;
        const q = parseInt(rawQty?.toString()?.trim() || '1', 10);
        this.buyNowQty = (!isNaN(q) && q > 0) ? q : 1;
      }
    }

    const rawIds = this.route.snapshot.queryParams['selectedIds'];
    if (rawIds && !this.isBuyNow) {
      this.selectedProductIds = rawIds.toString().split(',')
        .map((id: string) => parseInt(id.trim(), 10))
        .filter((num: number) => !isNaN(num) && num > 0);
    }
    this.loadData();
  }

  loadData(): void {
    this.loading = true;

    if (this.isBuyNow && this.buyNowProductId) {
      this.productService.getProductById(this.buyNowProductId).subscribe({
        next: (prod) => {
          const qty = this.buyNowQty || 1;
          const subtotal = prod.price * qty;
          this.cart = {
            cartId: 0,
            items: [{
              cartItemId: 0,
              productId: prod.productId,
              productName: prod.productName,
              mainImageURL: prod.mainImageURL,
              price: prod.price,
              quantity: qty,
              subtotal: subtotal
            }],
            totalAmount: subtotal,
            discountAmount: 0,
            finalAmount: subtotal
          };
          this.loadAddresses();
        },
        error: () => {
          this.cart = null;
          this.loadAddresses();
        }
      });
    } else {
      this.cartService.getCart().subscribe({
        next: (c) => {
          if (c && this.selectedProductIds.length > 0) {
            const filteredItems = c.items.filter(item => this.selectedProductIds.includes(item.productId));
            const subtotal = filteredItems.reduce((acc, item) => acc + (item.price * item.quantity), 0);
            this.cart = {
              ...c,
              items: filteredItems,
              totalAmount: subtotal,
              finalAmount: Math.max(0, subtotal - (c.discountAmount || 0))
            };
          } else {
            this.cart = c;
          }
          this.loadAddresses();
        },
        error: () => {
          this.cart = null;
          this.loadAddresses();
        }
      });
    }
  }

  loadAddresses(): void {
    this.userService.getAddresses().subscribe({
      next: (addrs) => {
        this.addresses = addrs || [];
        const defaultAddr = this.addresses.find((a: any) => a.isDefault) || this.addresses[0];
        if (defaultAddr && defaultAddr.id) {
          this.selectedAddressId = defaultAddr.id;
        }
        this.loading = false;
      },
      error: () => this.loading = false
    });
  }

  selectPaymentMethod(method: 'COD' | 'CARD' | 'UPI' | 'RAZORPAY'): void {
    this.paymentMethod = method;
    if (method === 'CARD') {
      this.cardError = '';
    }
  }

  // 1-Click Sandbox Test Card Autofill (Authorize.Net official test card)
  autofillTestCard(): void {
    this.cardData.cardNumber = '4111 1111 1111 1111'; // Authorize.Net sandbox VISA
    this.cardData.cardHolder = this.authService.currentUser()?.name || 'Test User';
    this.cardData.expiryMonth = '12';
    this.cardData.expiryYear = '2030';
    this.cardData.cvv = '123';
    this.cardError = '';
    this.showToast('\u26a1 Sandbox Test Card (VISA 4111...) filled! This is an Authorize.Net test card.');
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

  saveAddress(): void {
    if (!this.newAddress.fullName || !this.newAddress.phone ||
        !this.newAddress.streetAddress || !this.newAddress.city ||
        !this.newAddress.state || !this.newAddress.zipCode) {
      this.showToast('Please fill all required fields (Name, Phone, Street, City, State, ZIP)', true);
      return;
    }

    this.userService.addAddress(this.newAddress).subscribe({
      next: (saved: any) => {
        this.userService.getAddresses().subscribe({
          next: (addrs) => {
            this.addresses = addrs || [];
            const newId = saved?.id;
            if (newId) this.selectedAddressId = newId;
            else {
              const def = this.addresses.find(a => a.isDefault) || this.addresses[this.addresses.length - 1];
              if (def?.id) this.selectedAddressId = def.id;
            }
          }
        });
        this.showAddAddressModal = false;
        this.newAddress = { fullName: '', phone: '', streetAddress: '', city: '', state: '', zipCode: '', isDefault: true };
        this.showToast('New shipping address saved!');
      },
      error: () => this.showToast('Failed to save address', true)
    });
  }

  // Primary Checkout Trigger
  handleCheckout(): void {
    if (!this.selectedAddressId) {
      this.showAddressError = true;
      this.showToast('⚠️ Please select or add a shipping address to continue.', true);
      // Scroll to the address section
      setTimeout(() => {
        const el = document.getElementById('address-error-banner') ||
                   document.querySelector('.checkout-card');
        el?.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }, 50);
      return;
    }

    this.showAddressError = false;

    if (!this.cart || this.cart.items.length === 0) {
      this.showToast('Your cart is empty. Please add items before checkout.', true);
      return;
    }

    if (this.paymentMethod === 'CARD') {
      this.showCardModal = true;
      return;
    }

    if (this.paymentMethod === 'UPI') {
      this.showUpiModal = true;
      return;
    }

    if (this.paymentMethod === 'RAZORPAY') {
      this.launchRazorpayCheckout();
      return;
    }

    // Default COD
    this.placeDirectCodOrder();
  }

  private handlePostOrderCartCleanup(): void {
    if (this.selectedProductIds.length > 0) {
      const cartItemCount = this.cart?.items?.length || 0;
      if (cartItemCount > 0 && this.selectedProductIds.length >= cartItemCount) {
        this.cartService.clearCart().subscribe();
      } else {
        // Remove each checked-out product from customer cart
        this.selectedProductIds.forEach(pId => {
          this.cartService.removeItem(pId).subscribe();
        });
        setTimeout(() => this.cartService.getCart().subscribe(), 300);
      }
    } else {
      // Entire cart was checked out
      this.cartService.clearCart().subscribe();
    }
  }

  // 1. Cash on Delivery
  placeDirectCodOrder(): void {
    this.submittingOrder = true;
    const place$ = (this.isBuyNow && this.buyNowProductId)
      ? this.orderService.buyNow({
          productId: this.buyNowProductId,
          quantity: this.buyNowQty,
          addressId: this.selectedAddressId!,
          paymentMethod: 'COD',
          couponCode: this.couponCode || undefined
        })
      : this.orderService.placeOrder({
          addressId: this.selectedAddressId!,
          paymentMethod: 'COD',
          couponCode: this.couponCode || undefined,
          selectedProductIds: this.selectedProductIds.length > 0 ? this.selectedProductIds : undefined
        });

    place$.subscribe({
      next: () => {
        this.submittingOrder = false;
        if (!this.isBuyNow) {
          this.handlePostOrderCartCleanup();
        }
        this.notificationService.loadNotifications().subscribe({ error: () => {} });
        this.showToast('🎉 Order placed successfully with Cash on Delivery!');
        this.router.navigate(['/orders']);
      },
      error: (err) => {
        this.submittingOrder = false;
        this.showToast(err.error?.message || 'Order creation failed. Please check your cart and address.', true);
      }
    });
  }

  // 2. Authorize.Net Card Processing
  submitCardPayment(): void {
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

    // Step 1: Create order in PENDING_PAYMENT state
    const place$ = (this.isBuyNow && this.buyNowProductId)
      ? this.orderService.buyNow({
          productId: this.buyNowProductId,
          quantity: this.buyNowQty,
          addressId: this.selectedAddressId!,
          paymentMethod: 'CARD',
          couponCode: this.couponCode || undefined
        })
      : this.orderService.placeOrder({
          addressId: this.selectedAddressId!,
          paymentMethod: 'CARD',
          couponCode: this.couponCode || undefined,
          selectedProductIds: this.selectedProductIds.length > 0 ? this.selectedProductIds : undefined
        });

    place$.subscribe({
      next: (orderRes: any) => {
        const orderId = orderRes.orderId || orderRes.id;
        const totalAmount = orderRes.totalAmount || (this.cart?.finalAmount || 0);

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
          next: (payRes: any) => {
            this.processingCard = false;
            this.showCardModal = false;
            if (!this.isBuyNow) {
              this.handlePostOrderCartCleanup();
            }
            this.notificationService.loadNotifications().subscribe({ error: () => {} });
            this.showToast('🎉 Payment Approved via Authorize.Net! Order confirmed.');
            this.router.navigate(['/orders']);
          },
          error: (payErr: any) => {
            this.processingCard = false;
            // Cart is NOT cleared — payment failed, order stays in PENDING_PAYMENT
            this.cardError = payErr.error?.message || 'Card payment declined. Please check your card details and try again.';
            this.showToast('❌ ' + this.cardError, true);
          }
        });
      },
      error: (orderErr: any) => {
        this.processingCard = false;
        this.cardError = orderErr.error?.message || 'Failed to initialize order. Please try again.';
        this.showToast('❌ ' + this.cardError, true);
      }
    });
  }

  // 3. Instant UPI Confirmation
  confirmUpiPayment(): void {
    this.submittingOrder = true;
    const place$ = (this.isBuyNow && this.buyNowProductId)
      ? this.orderService.buyNow({
          productId: this.buyNowProductId,
          quantity: this.buyNowQty,
          addressId: this.selectedAddressId!,
          paymentMethod: 'UPI',
          couponCode: this.couponCode || undefined
        })
      : this.orderService.placeOrder({
          addressId: this.selectedAddressId!,
          paymentMethod: 'UPI',
          couponCode: this.couponCode || undefined,
          selectedProductIds: this.selectedProductIds.length > 0 ? this.selectedProductIds : undefined
        });

    place$.subscribe({
      next: () => {
        this.submittingOrder = false;
        this.showUpiModal = false;
        if (!this.isBuyNow) {
          this.handlePostOrderCartCleanup();
        }
        this.notificationService.loadNotifications().subscribe({ error: () => {} });
        this.showToast('🎉 Order placed via UPI! Payment verification underway.');
        this.router.navigate(['/orders']);
      },
      error: (err) => {
        this.submittingOrder = false;
        this.showToast(err.error?.message || 'Order creation failed. Please try again.', true);
      }
    });
  }

  // 4. Razorpay Modal Gateway
  launchRazorpayCheckout(): void {
    this.processingRazorpay = true;
    const place$ = (this.isBuyNow && this.buyNowProductId)
      ? this.orderService.buyNow({
          productId: this.buyNowProductId,
          quantity: this.buyNowQty,
          addressId: this.selectedAddressId!,
          paymentMethod: 'RAZORPAY',
          couponCode: this.couponCode || undefined
        })
      : this.orderService.placeOrder({
          addressId: this.selectedAddressId!,
          paymentMethod: 'RAZORPAY',
          couponCode: this.couponCode || undefined,
          selectedProductIds: this.selectedProductIds.length > 0 ? this.selectedProductIds : undefined
        });

    place$.subscribe({
      next: (orderRes: any) => {
        const orderId = orderRes.orderId || orderRes.id;
        const totalAmount = orderRes.totalAmount || (this.cart?.finalAmount || 0);

        this.paymentService.createRazorpayOrder(orderId, totalAmount, 'INR').subscribe({
          next: (rzpOrder: any) => {
            const rzpOrderId = rzpOrder.orderId || rzpOrder.id || `order_mock_${orderId}`;
            const isMock = rzpOrder.isMock || rzpOrder.mock || !rzpOrder.keyId ||
                           (rzpOrder.keyId && (rzpOrder.keyId.includes('dummy') || rzpOrder.keyId.trim() === '')) ||
                           (rzpOrderId && rzpOrderId.startsWith('order_mock_'));

            const isSandbox = isMock || !rzpOrder.keyId ||
                              rzpOrder.keyId.startsWith('rzp_test_') ||
                              rzpOrder.keyId.includes('dummy') ||
                              rzpOrder.keyId.includes('placeholder');

            // Open the custom in-app Razorpay modal with 1-Click Test features
            if (isSandbox) {
              this.openRazorpayModal(orderId, rzpOrderId, totalAmount);
              return;
            }

            // For live keys, attempt Razorpay CDN script with automatic fallback
            this.loadRazorpayScript().then(() => {
              const currentUser = this.authService.currentUser();
              const options: any = {
                key: rzpOrder.keyId,
                amount: Math.round(totalAmount * 100),
                currency: rzpOrder.currency || 'INR',
                name: 'EntityKart',
                description: `Order #${orderId} Payment`,
                image: '/images/logo.jpg',
                order_id: rzpOrderId,
                handler: (response: any) => {
                  this.paymentService.verifyRazorpayPayment({
                    orderId: orderId,
                    amount: totalAmount,
                    razorpayOrderId: response.razorpay_order_id || rzpOrderId,
                    razorpayPaymentId: response.razorpay_payment_id || 'pay_' + Date.now(),
                    razorpaySignature: response.razorpay_signature || 'mock_signature',
                    customerEmail: currentUser?.email,
                    customerName: currentUser?.name
                  }).subscribe({
                    next: () => {
                      this.processingRazorpay = false;
                      if (!this.isBuyNow) {
                        this.handlePostOrderCartCleanup();
                      }
                      this.notificationService.loadNotifications().subscribe({ error: () => {} });
                      this.showToast('🎉 Razorpay Payment Verified! Order confirmed.');
                      this.router.navigate(['/orders']);
                    },
                    error: () => {
                      this.processingRazorpay = false;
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
                theme: { color: '#0066cc' },
                modal: {
                  ondismiss: () => {
                    this.processingRazorpay = false;
                    this.showToast('Razorpay checkout dismissed.', true);
                  }
                }
              };

              try {
                const rzp = new (window as any).Razorpay(options);
                rzp.open();
              } catch (e: any) {
                console.warn('Razorpay open failed, falling back to in-app modal', e);
                this.openRazorpayModal(orderId, rzpOrderId, totalAmount);
              }
            }).catch(() => {
              console.warn('Razorpay script load failed, falling back to in-app modal');
              this.openRazorpayModal(orderId, rzpOrderId, totalAmount);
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

  autofillRazorpayCard(type: 'visa' | 'mastercard' | 'rupay' = this.rzpSelectedTestCardType): void {
    this.rzpSelectedTestCardType = type;
    const name = this.authService.currentUser()?.name || 'MD SADIQUE AMIN';
    if (type === 'visa') {
      this.rzpCardData = {
        cardNumber: '4111 1111 1111 1111',
        cardHolder: name,
        expiryMonth: '12',
        expiryYear: '2030',
        cvv: '123'
      };
      this.showToast('⚡ VISA (Success) Test Card filled: 4111 1111 1111 1111 (12/30, CVV: 123)');
    } else if (type === 'mastercard') {
      this.rzpCardData = {
        cardNumber: '5123 4567 8901 2345',
        cardHolder: name,
        expiryMonth: '12',
        expiryYear: '2030',
        cvv: '123'
      };
      this.showToast('⚡ Mastercard (Success) Test Card filled: 5123 4567 8901 2345 (12/30, CVV: 123)');
    } else if (type === 'rupay') {
      this.rzpCardData = {
        cardNumber: '5085 0500 0000 0000',
        cardHolder: name,
        expiryMonth: '10',
        expiryYear: '2029',
        cvv: '123'
      };
      this.showToast('⚡ RuPay Domestic Card filled: 5085 0500 0000 0000 (10/29, CVV: 123)');
    }
  }

  autofillRazorpayUpi(status: 'success' | 'failure' = 'success'): void {
    this.rzpSelectedUpiApp = 'gpay';
    if (status === 'success') {
      this.rzpUpiId = 'success@razorpay';
      this.showToast('⚡ Razorpay Test UPI filled: success@razorpay (Instant Success)');
    } else {
      this.rzpUpiId = 'failure@razorpay';
      this.showToast('⚠️ Razorpay Test UPI filled: failure@razorpay (Simulated Failure)', true);
    }
  }

  selectRazorpayBank(bank: string): void {
    this.rzpSelectedBank = bank;
    this.showToast(`🏦 Test Bank selected: ${bank}`);
  }

  autofillRazorpayBank(bank: string = 'HDFC Bank'): void {
    this.selectRazorpayBank(bank);
    this.showToast(`⚡ 1-Click NetBanking selected: ${bank}`);
  }

  openRazorpayModal(orderId: number, rzpOrderId: string, totalAmount: number): void {
    this.rzpCreatedOrderId = orderId;
    this.rzpApiOrderId = rzpOrderId;
    this.rzpAmount = totalAmount;
    this.showRazorpayModal = true;
    this.processingRazorpay = false;
    if (!this.rzpUpiId) {
      this.rzpUpiId = 'success@razorpay';
    }
    const name = this.authService.currentUser()?.name || 'MD SADIQUE AMIN';
    this.rzpCardData.cardHolder = name;
  }

  closeRazorpayModal(): void {
    this.showRazorpayModal = false;
    this.processingRazorpay = false;
    this.showToast('Razorpay payment modal closed.', true);
  }

  confirmRazorpayPayment(): void {
    if (!this.rzpCreatedOrderId) return;
    this.rzpProcessingPayment = true;
    const currentUser = this.authService.currentUser();

    // Support simulated failure testing if user picked failure@razorpay
    const isFailureSimulation = (this.rzpSelectedTab === 'UPI' && this.rzpUpiId === 'failure@razorpay');
    const signature = isFailureSimulation ? 'simulated_invalid_signature' : 'mock_signature';

    this.paymentService.verifyRazorpayPayment({
      orderId: this.rzpCreatedOrderId,
      amount: this.rzpAmount,
      razorpayOrderId: this.rzpApiOrderId || `order_mock_${this.rzpCreatedOrderId}`,
      razorpayPaymentId: 'pay_' + Math.random().toString(36).substring(2, 12),
      razorpaySignature: signature,
      customerEmail: currentUser?.email,
      customerName: currentUser?.name
    }).subscribe({
      next: () => {
        this.rzpProcessingPayment = false;
        this.showRazorpayModal = false;
        if (!this.isBuyNow) {
          this.handlePostOrderCartCleanup();
        }
        this.notificationService.loadNotifications().subscribe({ error: () => {} });
        this.showToast('🎉 Razorpay Payment Verified! Order confirmed.');
        this.router.navigate(['/orders']);
      },
      error: (err) => {
        this.rzpProcessingPayment = false;
        this.showToast(err.error?.error || err.error?.message || 'Payment verification failed (Simulated test failure).', true);
        if (!isFailureSimulation) {
          this.router.navigate(['/orders']);
        }
      }
    });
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

  showToast(msg: string, isError = false): void {
    this.toastMessage = msg;
    this.toastIsError = isError;
    setTimeout(() => {
      this.toastMessage = '';
      this.toastIsError = false;
    }, 4000);
  }

  onImgError(event: Event): void {
    const target = event.target as HTMLImageElement;
    if (target) {
      target.src = 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="80" height="80" viewBox="0 0 24 24" fill="none" stroke="%236366f1" stroke-width="1.5"><rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/></svg>';
    }
  }
}
