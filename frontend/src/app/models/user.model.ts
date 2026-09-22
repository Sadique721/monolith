/** Matches backend UserDTO */
export interface User {
  id?: number;       // backend UserDTO field
  userId?: number;   // Angular convenience alias (set from LoginResponse)
  name: string;
  email: string;
  role: string;
  gender?: string;
  contactNum?: string;
  profilePicURL?: string;
  active?: boolean;
  createdAt?: string;
}

export interface AuthResponse {
  token: string;
  refreshToken?: string;
  userId: number;
  email: string;
  name: string;
  role: string;
}

/** Exactly matches backend AddressDTO - do NOT rename these fields */
export interface Address {
  id?: number;            // backend: id (was addressId on frontend - WRONG)
  fullName: string;       // backend: fullName @Column(nullable=false)
  phone: string;          // backend: phone   @Column(nullable=false)
  streetAddress: string;  // backend: streetAddress (NOT 'street')
  city: string;
  state: string;
  zipCode: string;        // backend: zipCode (NOT 'postalCode')
  isDefault: boolean;
  // NOTE: 'addressType' and 'country' do NOT exist in backend - removed
}
