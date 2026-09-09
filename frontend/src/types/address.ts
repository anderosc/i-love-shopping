export interface Address {
  id: number
  firstName: string
  lastName: string
  companyName: string | null
  addressLine1: string
  addressLine2: string | null
  city: string
  state: string | null
  postalCode: string
  countryCode: string
  phone: string | null
  defaultShipping: boolean
  defaultBilling: boolean
  createdAt?: string
  updatedAt?: string
}

export interface AddressInput {
  firstName: string
  lastName: string
  companyName?: string
  addressLine1: string
  addressLine2?: string
  city: string
  state?: string
  postalCode: string
  countryCode: string
  phone?: string
  defaultShipping?: boolean
  defaultBilling?: boolean
}
