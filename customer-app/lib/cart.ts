import * as SecureStore from 'expo-secure-store';

export type CartItem = {
  variantId: number;
  productId: number;
  productName: string;
  packSize: string;
  unit: string;
  price: number;
  quantity: number;
};

const KEY = 'dairy_customer_cart';

export async function readCart(): Promise<CartItem[]> {
  const raw = await SecureStore.getItemAsync(KEY);
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    await SecureStore.deleteItemAsync(KEY);
    return [];
  }
}

export async function writeCart(items: CartItem[]): Promise<void> {
  await SecureStore.setItemAsync(KEY, JSON.stringify(items));
}

export async function addCartItem(item: Omit<CartItem, 'quantity'>): Promise<CartItem[]> {
  const current = await readCart();
  const found = current.find(x => x.variantId === item.variantId);
  const next = found
    ? current.map(x => x.variantId === item.variantId ? { ...x, quantity: x.quantity + 1 } : x)
    : [...current, { ...item, quantity: 1 }];
  await writeCart(next);
  return next;
}

export async function changeCartQuantity(variantId: number, delta: number): Promise<CartItem[]> {
  const next = (await readCart())
    .map(x => x.variantId === variantId ? { ...x, quantity: x.quantity + delta } : x)
    .filter(x => x.quantity > 0);
  await writeCart(next);
  return next;
}

export async function clearCart(): Promise<void> {
  await SecureStore.deleteItemAsync(KEY);
}
