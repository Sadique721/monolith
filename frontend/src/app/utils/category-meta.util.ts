export interface CategoryMeta {
  icon: string;
  gradient: string;
  badge: string;
  subName: string;
  itemCount: string;
  iconBg: string;
  iconBorder: string;
  iconShadow: string;
  accentColor: string;
}

export const CATEGORY_META_MAP: Record<string, CategoryMeta> = {
  'Electronics': {
    icon: '📱',
    gradient: 'linear-gradient(135deg, rgba(99, 102, 241, 0.10), rgba(168, 85, 247, 0.16))',
    badge: 'Trending Tech',
    subName: 'Mobile Phones, Audio & Smart Tech',
    itemCount: '85+ Products',
    iconBg: '#eef2ff',
    iconBorder: 'rgba(99, 102, 241, 0.3)',
    iconShadow: '0 6px 18px rgba(99, 102, 241, 0.22)',
    accentColor: '#4f46e5'
  },
  'Fashion': {
    icon: '👗',
    gradient: 'linear-gradient(135deg, rgba(244, 63, 94, 0.10), rgba(251, 113, 133, 0.18))',
    badge: 'New Season',
    subName: 'Designer Apparel, Footwear & Trends',
    itemCount: '120+ Products',
    iconBg: '#fff1f2',
    iconBorder: 'rgba(244, 63, 94, 0.3)',
    iconShadow: '0 6px 18px rgba(244, 63, 94, 0.22)',
    accentColor: '#e11d48'
  },
  'Home & Kitchen': {
    icon: '🍳',
    gradient: 'linear-gradient(135deg, rgba(249, 115, 22, 0.10), rgba(251, 146, 60, 0.18))',
    badge: 'Home Style',
    subName: 'Cookware, Dinnerware & Living Decor',
    itemCount: '95+ Products',
    iconBg: '#fff7ed',
    iconBorder: 'rgba(249, 115, 22, 0.3)',
    iconShadow: '0 6px 18px rgba(249, 115, 22, 0.22)',
    accentColor: '#ea580c'
  },
  'Beauty & Personal Care': {
    icon: '💄',
    gradient: 'linear-gradient(135deg, rgba(236, 72, 153, 0.10), rgba(244, 114, 182, 0.18))',
    badge: 'Luxury Care',
    subName: 'Skincare, Cosmetics & Designer Scents',
    itemCount: '85+ Products',
    iconBg: '#fdf2f8',
    iconBorder: 'rgba(236, 72, 153, 0.3)',
    iconShadow: '0 6px 18px rgba(236, 72, 153, 0.22)',
    accentColor: '#db2777'
  },
  'Grocery': {
    icon: '🥦',
    gradient: 'linear-gradient(135deg, rgba(34, 197, 94, 0.10), rgba(74, 222, 128, 0.18))',
    badge: 'Fresh Daily',
    subName: 'Farm Fresh Produce, Staples & Snacks',
    itemCount: '110+ Products',
    iconBg: '#f0fdf4',
    iconBorder: 'rgba(34, 197, 94, 0.3)',
    iconShadow: '0 6px 18px rgba(34, 197, 94, 0.22)',
    accentColor: '#16a34a'
  },
  'Sports & Fitness': {
    icon: '🏋️',
    gradient: 'linear-gradient(135deg, rgba(16, 185, 129, 0.10), rgba(20, 184, 166, 0.18))',
    badge: 'Active Gear',
    subName: 'Gym Equipment, Yoga & Supplements',
    itemCount: '84+ Products',
    iconBg: '#ecfdf5',
    iconBorder: 'rgba(16, 185, 129, 0.3)',
    iconShadow: '0 6px 18px rgba(16, 185, 129, 0.22)',
    accentColor: '#059669'
  },
  'Books & Education': {
    icon: '📚',
    gradient: 'linear-gradient(135deg, rgba(14, 165, 233, 0.10), rgba(56, 189, 248, 0.18))',
    badge: 'Bestsellers',
    subName: 'Academics, Literature & Fine Pens',
    itemCount: '90+ Products',
    iconBg: '#f0f9ff',
    iconBorder: 'rgba(14, 165, 233, 0.3)',
    iconShadow: '0 6px 18px rgba(14, 165, 233, 0.22)',
    accentColor: '#0284c7'
  },
  'Toys & Games': {
    icon: '🎮',
    gradient: 'linear-gradient(135deg, rgba(139, 92, 246, 0.10), rgba(167, 139, 250, 0.18))',
    badge: 'Fun & Play',
    subName: 'Action Figures, Board & Video Games',
    itemCount: '83+ Products',
    iconBg: '#f5f3ff',
    iconBorder: 'rgba(139, 92, 246, 0.3)',
    iconShadow: '0 6px 18px rgba(139, 92, 246, 0.22)',
    accentColor: '#7c3aed'
  },
  'Automotive': {
    icon: '🏎️',
    gradient: 'linear-gradient(135deg, rgba(100, 116, 139, 0.10), rgba(148, 163, 184, 0.18))',
    badge: 'Smart Drive',
    subName: 'Car Care, Electronics & Accessories',
    itemCount: '75+ Products',
    iconBg: '#f8fafc',
    iconBorder: 'rgba(100, 116, 139, 0.3)',
    iconShadow: '0 6px 18px rgba(100, 116, 139, 0.22)',
    accentColor: '#475569'
  },
  'Health & Wellness': {
    icon: '🌿',
    gradient: 'linear-gradient(135deg, rgba(34, 197, 94, 0.10), rgba(21, 128, 61, 0.18))',
    badge: '100% Pure',
    subName: 'Artisan Wellness Teas & Herbal Care',
    itemCount: '80+ Products',
    iconBg: '#f0fdf4',
    iconBorder: 'rgba(34, 197, 94, 0.3)',
    iconShadow: '0 6px 18px rgba(34, 197, 94, 0.22)',
    accentColor: '#15803d'
  },
  'Pet Supplies': {
    icon: '🐾',
    gradient: 'linear-gradient(135deg, rgba(20, 184, 166, 0.10), rgba(13, 148, 136, 0.18))',
    badge: 'Pet Loved',
    subName: 'Pet Nutrition, Toys & Care Essentials',
    itemCount: '65+ Products',
    iconBg: '#f0fdfa',
    iconBorder: 'rgba(20, 184, 166, 0.3)',
    iconShadow: '0 6px 18px rgba(20, 184, 166, 0.22)',
    accentColor: '#0d9488'
  },
  'Jewelry & Watches': {
    icon: '💎',
    gradient: 'linear-gradient(135deg, rgba(234, 179, 8, 0.10), rgba(202, 138, 4, 0.18))',
    badge: 'Prestige',
    subName: 'Fine Jewelry, Luxury Chronos & Gems',
    itemCount: '70+ Products',
    iconBg: '#fefce8',
    iconBorder: 'rgba(234, 179, 8, 0.3)',
    iconShadow: '0 6px 18px rgba(234, 179, 8, 0.22)',
    accentColor: '#ca8a04'
  }
};

export function getCategoryMeta(catName: string): CategoryMeta {
  if (!catName || !catName.trim()) {
    return {
      icon: '✨',
      gradient: 'linear-gradient(135deg, rgba(99, 102, 241, 0.08), rgba(168, 85, 247, 0.14))',
      badge: 'Curated',
      subName: 'Verified EntityKart Catalog',
      itemCount: '80+ Products',
      iconBg: '#eef2ff',
      iconBorder: 'rgba(99, 102, 241, 0.25)',
      iconShadow: '0 4px 12px rgba(99, 102, 241, 0.15)',
      accentColor: '#4f46e5'
    };
  }

  const normalized = catName.trim().toLowerCase();

  // 1. Direct exact key match
  const exactKey = Object.keys(CATEGORY_META_MAP).find(k => k.toLowerCase() === normalized);
  if (exactKey) {
    return CATEGORY_META_MAP[exactKey];
  }

  // 2. Contextual Keyword Heuristics (Ensures NO category ever gets duplicate icon)
  if (normalized.includes('fashion') || normalized.includes('cloth') || normalized.includes('apparel') || normalized.includes('wear') || normalized.includes('shirt') || normalized.includes('dress')) {
    return CATEGORY_META_MAP['Fashion'];
  }
  if (normalized.includes('home') || normalized.includes('kitchen') || normalized.includes('cook') || normalized.includes('dining') || normalized.includes('furnitur')) {
    return CATEGORY_META_MAP['Home & Kitchen'];
  }
  if (normalized.includes('beauty') || normalized.includes('care') || normalized.includes('cosmetic') || normalized.includes('makeup') || normalized.includes('skin') || normalized.includes('groom')) {
    return CATEGORY_META_MAP['Beauty & Personal Care'];
  }
  if (normalized.includes('groc') || normalized.includes('food') || normalized.includes('market') || normalized.includes('snack') || normalized.includes('fruit') || normalized.includes('vegetable')) {
    return CATEGORY_META_MAP['Grocery'];
  }
  if (normalized.includes('book') || normalized.includes('edu') || normalized.includes('station') || normalized.includes('read') || normalized.includes('study')) {
    return CATEGORY_META_MAP['Books & Education'];
  }
  if (normalized.includes('sport') || normalized.includes('fit') || normalized.includes('gym') || normalized.includes('yoga') || normalized.includes('workout')) {
    return CATEGORY_META_MAP['Sports & Fitness'];
  }
  if (normalized.includes('toy') || normalized.includes('game') || normalized.includes('kid') || normalized.includes('play')) {
    return CATEGORY_META_MAP['Toys & Games'];
  }
  if (normalized.includes('auto') || normalized.includes('car') || normalized.includes('motor') || normalized.includes('vehicle') || normalized.includes('drive')) {
    return CATEGORY_META_MAP['Automotive'];
  }
  if (normalized.includes('health') || normalized.includes('well') || normalized.includes('med') || normalized.includes('herbal') || normalized.includes('ayur')) {
    return CATEGORY_META_MAP['Health & Wellness'];
  }
  if (normalized.includes('tech') || normalized.includes('phone') || normalized.includes('laptop') || normalized.includes('audio') || normalized.includes('electr')) {
    return CATEGORY_META_MAP['Electronics'];
  }
  if (normalized.includes('pet') || normalized.includes('dog') || normalized.includes('cat')) {
    return CATEGORY_META_MAP['Pet Supplies'];
  }
  if (normalized.includes('jewel') || normalized.includes('watch') || normalized.includes('gold') || normalized.includes('diamond')) {
    return CATEGORY_META_MAP['Jewelry & Watches'];
  }

  // 3. Dynamic Unique Fallback
  return {
    icon: '✨',
    gradient: 'linear-gradient(135deg, rgba(99, 102, 241, 0.08), rgba(168, 85, 247, 0.14))',
    badge: 'Special Collection',
    subName: 'Exclusive Handpicked Items',
    itemCount: '75+ Products',
    iconBg: '#eef2ff',
    iconBorder: 'rgba(99, 102, 241, 0.25)',
    iconShadow: '0 4px 12px rgba(99, 102, 241, 0.15)',
    accentColor: '#4f46e5'
  };
}
