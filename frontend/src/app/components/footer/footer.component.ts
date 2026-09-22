import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <footer class="footer">
      <div class="container footer-grid">
        <div class="footer-brand">
          <div style="display: flex; align-items: center; gap: 0.75rem; margin-bottom: 1rem;">
            <img src="/images/logo.jpg" alt="EntityKart" style="width: 40px; height: 40px; border-radius: 10px; object-fit: cover; box-shadow: 0 4px 12px rgba(99, 102, 241, 0.4);" />
            <h3 class="logo" style="margin: 0;"><span class="logo-accent">Entity</span>Kart</h3>
          </div>
          <p>India's premier high-performance e-commerce platform powering top tech, fashion, lifestyle, and home products directly from database inventory.</p>
        </div>
        <div class="footer-links">
          <h4>Explore Catalog</h4>
          <a routerLink="/products" [queryParams]="{categoryId: 1}">Electronics</a>
          <a routerLink="/products" [queryParams]="{categoryId: 2}">Home & Office</a>
          <a routerLink="/products" [queryParams]="{categoryId: 3}">Apparel & Wear</a>
          <a routerLink="/products" [queryParams]="{categoryId: 4}">Sports & Fitness</a>
        </div>
        <div class="footer-links">
          <h4>Customer Care</h4>
          <a routerLink="/orders">Track My Order</a>
          <a routerLink="/returns">Returns & Refunds</a>
          <a routerLink="/cart">Shopping Cart</a>
          <a routerLink="/profile">Account Settings</a>
          <a href="mailto:entitykart@gmail.com" style="color: #818cf8; font-weight: 600;">✉️ entitykart&#64;gmail.com</a>
        </div>
        <div class="footer-links">
          <h4>Secure Payments & Trust</h4>
          <p>🔒 256-Bit SSL Encrypted Transactions</p>
          <p>💳 Credit/Debit Card, UPI, NetBanking, Razorpay & COD Available</p>
        </div>
      </div>
      <div class="footer-bottom container">
        <p>© 2026 EntityKart Monolith Enterprise. All Rights Reserved.</p>
      </div>
    </footer>
  `,
  styles: [`
    .footer {
      background: #0f172a;
      color: #94a3b8;
      padding: 2rem 0 6rem;
      margin-top: auto;
    }
    .footer-grid {
      display: grid;
      grid-template-columns: 2fr 1fr 1fr 1.5fr;
      gap: 2.5rem;
      margin-bottom: 3rem;
    }
    .footer-brand h3 {
      color: white;
      margin-bottom: 1rem;
    }
    .footer-brand p {
      font-size: 0.9rem;
      line-height: 1.6;
    }
    .footer-links h4 {
      color: white;
      font-size: 1.1rem;
      margin-bottom: 1rem;
    }
    .footer-links a {
      display: block;
      color: #cbd5e1;
      text-decoration: none;
      font-size: 0.9rem;
      margin-bottom: 0.6rem;
      transition: var(--transition);
    }
    .footer-links a:hover {
      color: var(--primary);
    }
    .footer-bottom {
      border-top: 1px solid var(--dark-border);
      padding-top: 1.5rem;
      text-align: center;
      font-size: 0.85rem;
    }
    @media (max-width: 900px) {
      .footer-grid {
        grid-template-columns: 1fr 1fr;
      }
    }
    @media (max-width: 480px) {
      .footer-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class FooterComponent {}
