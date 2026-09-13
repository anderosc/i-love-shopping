import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import Button from '../../components/button/Button'
import Input from '../../components/input/Input'
import { useAuth } from '../../context/useAuth'
import { useCart } from '../../context/useCart'
import { getAddresses } from '../../api/addressApi'
import { getCountries } from '../../api/countryApi'
import { getUserProfile } from '../../api/userApi'
import { placeOrder } from '../../api/orderApi'
import type { CountryPhone } from '../../api/countryApi'
import type { Address } from '../../types/address'
import type { CheckoutAddressInput, Order, PaymentMethod } from '../../types/order'
import './Checkout.css'

const emptyShippingAddress: CheckoutAddressInput = {
  firstName: '',
  lastName: '',
  companyName: '',
  addressLine1: '',
  addressLine2: '',
  city: '',
  state: '',
  postalCode: '',
  countryCode: '',
  phone: '',
}

export default function Checkout() {
  const { token } = useAuth()
  const { cart, refreshCart } = useCart()
  const navigate = useNavigate()

  const [addresses, setAddresses] = useState<Address[]>([])
  const [loadingAddresses, setLoadingAddresses] = useState(true)
  const [selectedAddressId, setSelectedAddressId] = useState<number | 'new'>('new')
  const [shippingAddress, setShippingAddress] = useState<CheckoutAddressInput>(emptyShippingAddress)
  const [countries, setCountries] = useState<CountryPhone[]>([])
  const [phoneCountryCode, setPhoneCountryCode] = useState('')

  const [contactEmail, setContactEmail] = useState('')
  const [contactPhone, setContactPhone] = useState('')

  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('card')
  const [cardNumber, setCardNumber] = useState('')
  const [cardExpiry, setCardExpiry] = useState('')
  const [cardCvv, setCardCvv] = useState('')

  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [order, setOrder] = useState<Order | null>(null)

  useEffect(() => {
    getUserProfile(token)
      .then((profile) => setContactEmail(profile.email ?? ''))
      .catch(() => {})

    getAddresses(token)
      .then((data) => {
        setAddresses(data)
        const defaultAddress = data.find((address) => address.defaultShipping) ?? data[0]
        if (defaultAddress) {
          setSelectedAddressId(defaultAddress.id)
        }
      })
      .catch(() => {})
      .finally(() => setLoadingAddresses(false))
  }, [token])

  useEffect(() => {
    const setCountry = (countryCode: string, replaceCurrent = false) => {
      setShippingAddress((current) =>
        current.countryCode && !replaceCurrent ? current : { ...current, countryCode: countryCode.toUpperCase() },
      )
      setPhoneCountryCode((current) => (current && !replaceCurrent ? current : countryCode.toUpperCase()))
    }
    const setLocaleCountry = () => {
      const localeCountry = navigator.language.split('-')[1]
      if (localeCountry) {
        setCountry(localeCountry)
      }
    }

    getCountries()
      .then((data) => {
        setCountries(data)
        if (!navigator.geolocation) {
          setLocaleCountry()
          return
        }
        navigator.geolocation.getCurrentPosition(
          async ({ coords }) => {
            try {
              const response = await fetch(
                `https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${coords.latitude}&longitude=${coords.longitude}&localityLanguage=en`,
              )
              const location = (await response.json()) as { countryCode?: string }
              const countryCode = location.countryCode?.toUpperCase()
              if (countryCode && data.some((country) => country.code === countryCode)) {
                setCountry(countryCode, true)
                return
              }
            } catch {
              // Browser locale remains a non-location fallback when reverse geocoding is unavailable.
            }
            setLocaleCountry()
          },
          setLocaleCountry,
          { maximumAge: 3_600_000, timeout: 5_000 },
        )
      })
      .catch(() => {})
  }, [])

  const updateShippingField = (field: keyof CheckoutAddressInput, value: string) => {
    setShippingAddress((current) => ({ ...current, [field]: value }))
  }

  const selectedPhoneCountry = countries.find((country) => country.code === phoneCountryCode)
  const phoneNumber = (value: string) =>
    value && selectedPhoneCountry ? `+${selectedPhoneCountry.dialCode.replace(/\D/g, '')}${value}` : value || undefined

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!event.currentTarget.checkValidity()) {
      event.currentTarget.reportValidity()
      return
    }
    setSubmitting(true)
    setError('')

    try {
      const placedOrder = await placeOrder(token, {
        contactEmail,
        contactPhone: phoneNumber(contactPhone),
        addressId: selectedAddressId === 'new' ? undefined : selectedAddressId,
        shippingAddress:
          selectedAddressId === 'new'
            ? { ...shippingAddress, phone: undefined }
            : undefined,
        paymentMethod,
        cardNumber: paymentMethod === 'card' ? cardNumber : undefined,
        cardExpiry: paymentMethod === 'card' ? cardExpiry : undefined,
      })
      setCardNumber('')
      setCardExpiry('')
      setCardCvv('')
      setOrder(placedOrder)
      await refreshCart()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not place the order.')
    } finally {
      setSubmitting(false)
    }
  }

  if (order) {
    return (
      <main className="checkout-page">
        <div className="checkout-confirmation">
          <h1>Thank you for your order!</h1>
          <p>
            Order <strong>#{order.id}</strong> has been placed and a confirmation was sent to {order.contactEmail}.
          </p>

          <ul className="checkout-confirmation-items">
            {order.items.map((item) => (
              <li key={item.productId}>
                <span>
                  {item.productName} × {item.quantity}
                </span>
                <span>
                  {order.currency} {item.lineTotal.toFixed(2)}
                </span>
              </li>
            ))}
          </ul>

          <div className="checkout-confirmation-total">
            <span>Total</span>
            <span>
              {order.currency} {order.total.toFixed(2)}
            </span>
          </div>

          <p className="checkout-confirmation-shipping">
            Shipping to {order.shippingFirstName} {order.shippingLastName}, {order.shippingAddressLine1},{' '}
            {order.shippingCity} {order.shippingPostalCode}, {order.shippingCountryCode}
          </p>
          <p className="checkout-confirmation-payment">Payment: {order.paymentReference ?? order.paymentMethod}</p>

          <Button type="button" onClick={() => navigate('/shop')}>
            Continue shopping
          </Button>
        </div>
      </main>
    )
  }

  if (cart.items.length === 0) {
    return (
      <main className="checkout-page">
        <div className="checkout-empty">
          <h1>Checkout</h1>
          <p>Your cart is empty. Add some products before checking out.</p>
          <Link to="/shop" className="cart-shop-link">
            Continue shopping
          </Link>
        </div>
      </main>
    )
  }

  return (
    <main className="checkout-page">
      <h1>Checkout</h1>

      <form className="checkout-layout" onSubmit={handleSubmit}>
        <div className="checkout-form-sections">
          <section className="checkout-section">
            <h2>Contact information</h2>
            <div className="checkout-field-row">
              <Input
                label="Email"
                id="contact-email"
                type="email"
                required
                value={contactEmail}
                onChange={(e) => setContactEmail(e.target.value)}
              />
              <div className="checkout-phone-fields">
                <label className="form-field" htmlFor="contact-phone-code">
                  Calling code
                  <select
                    id="contact-phone-code"
                    required
                    value={phoneCountryCode}
                    onChange={(e) => setPhoneCountryCode(e.target.value)}
                  >
                    <option value="">Select code</option>
                    {countries.map((country) => (
                      <option key={country.code} value={country.code}>
                        {country.dialCode} {country.name}
                      </option>
                    ))}
                  </select>
                </label>
                <Input
                  label="Phone number"
                  id="contact-phone"
                  type="tel"
                  inputMode="numeric"
                  pattern="[0-9]{4,14}"
                  title="Enter 4 to 14 digits."
                  required
                  value={contactPhone}
                  onChange={(e) => setContactPhone(e.target.value.replace(/\D/g, ''))}
                />
              </div>
            </div>
          </section>

          <section className="checkout-section">
            <h2>Shipping address</h2>

            {!loadingAddresses && addresses.length > 0 && (
              <div className="checkout-address-list">
                {addresses.map((address) => (
                  <label key={address.id} className="checkout-address-option">
                    <input
                      type="radio"
                      name="address"
                      checked={selectedAddressId === address.id}
                      onChange={() => setSelectedAddressId(address.id)}
                    />
                    <span>
                      {address.firstName} {address.lastName}, {address.addressLine1}, {address.city}{' '}
                      {address.postalCode}, {address.countryCode}
                    </span>
                  </label>
                ))}
                <label className="checkout-address-option">
                  <input
                    type="radio"
                    name="address"
                    checked={selectedAddressId === 'new'}
                    onChange={() => setSelectedAddressId('new')}
                  />
                  <span>Use a new address</span>
                </label>
              </div>
            )}

            {selectedAddressId === 'new' && (
              <div className="checkout-field-grid">
                <Input
                  label="First name"
                  id="shipping-first-name"
                  required
                  value={shippingAddress.firstName}
                  onChange={(e) => updateShippingField('firstName', e.target.value)}
                />
                <Input
                  label="Last name"
                  id="shipping-last-name"
                  required
                  value={shippingAddress.lastName}
                  onChange={(e) => updateShippingField('lastName', e.target.value)}
                />
                <Input
                  label="Company (optional)"
                  id="shipping-company"
                  value={shippingAddress.companyName}
                  onChange={(e) => updateShippingField('companyName', e.target.value)}
                />
                <Input
                  label="Address line 1"
                  id="shipping-address-1"
                  required
                  value={shippingAddress.addressLine1}
                  onChange={(e) => updateShippingField('addressLine1', e.target.value)}
                />
                <Input
                  label="Address line 2 (optional)"
                  id="shipping-address-2"
                  value={shippingAddress.addressLine2}
                  onChange={(e) => updateShippingField('addressLine2', e.target.value)}
                />
                <Input
                  label="City"
                  id="shipping-city"
                  required
                  value={shippingAddress.city}
                  onChange={(e) => updateShippingField('city', e.target.value)}
                />
                <Input
                  label="State (optional)"
                  id="shipping-state"
                  value={shippingAddress.state}
                  onChange={(e) => updateShippingField('state', e.target.value)}
                />
                <Input
                  label="Postal code"
                  id="shipping-postal-code"
                  required
                  pattern="[A-Za-z0-9][A-Za-z0-9 -]{1,11}"
                  title="Use 2 to 12 letters, numbers, spaces, or hyphens."
                  value={shippingAddress.postalCode}
                  onChange={(e) => updateShippingField('postalCode', e.target.value)}
                />
                <label className="form-field" htmlFor="shipping-country-code">
                  Country
                  <select
                    id="shipping-country-code"
                    required
                    value={shippingAddress.countryCode}
                    onChange={(e) => updateShippingField('countryCode', e.target.value)}
                  >
                    <option value="">Select country</option>
                    {countries.map((country) => (
                      <option key={country.code} value={country.code}>
                        {country.name}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
            )}
          </section>

          <section className="checkout-section">
            <h2>Payment method</h2>
            <div className="checkout-payment-options">
              <label className="checkout-address-option">
                <input
                  type="radio"
                  name="payment"
                  checked={paymentMethod === 'card'}
                  onChange={() => setPaymentMethod('card')}
                />
                <span>Credit / Debit Card</span>
              </label>
              <label className="checkout-address-option">
                <input
                  type="radio"
                  name="payment"
                  checked={paymentMethod === 'paypal'}
                  onChange={() => setPaymentMethod('paypal')}
                />
                <span>PayPal</span>
              </label>
              <label className="checkout-address-option">
                <input
                  type="radio"
                  name="payment"
                  checked={paymentMethod === 'cod'}
                  onChange={() => setPaymentMethod('cod')}
                />
                <span>Cash on Delivery</span>
              </label>
            </div>

            {paymentMethod === 'card' && (
              <div className="checkout-field-grid">
                <Input
                  label="Card number"
                  id="card-number"
                  inputMode="numeric"
                  autoComplete="cc-number"
                  required
                  value={cardNumber}
                  onChange={(e) => setCardNumber(e.target.value)}
                />
                <Input
                  label="Expiry (MM/YY)"
                  id="card-expiry"
                  placeholder="MM/YY"
                  autoComplete="cc-exp"
                  required
                  value={cardExpiry}
                  onChange={(e) => setCardExpiry(e.target.value)}
                />
                <Input
                  label="CVV"
                  id="card-cvv"
                  inputMode="numeric"
                  autoComplete="cc-csc"
                  required
                  value={cardCvv}
                  onChange={(e) => setCardCvv(e.target.value)}
                />
              </div>
            )}
          </section>

          {error && <p className="checkout-error">{error}</p>}
        </div>

        <aside className="checkout-summary">
          <h2>Order summary</h2>
          <ul className="checkout-summary-items">
            {cart.items.map((item) => (
              <li key={item.id}>
                <span>
                  {item.productName} × {item.quantity}
                </span>
                <span>
                  {cart.currency} {(item.productPrice * item.quantity).toFixed(2)}
                </span>
              </li>
            ))}
          </ul>
          <div className="checkout-summary-total">
            <span>Total</span>
            <span>
              {cart.currency} {cart.subtotal.toFixed(2)}
            </span>
          </div>
          <Button type="submit" disabled={submitting}>
            {submitting ? 'Placing order...' : 'Place order'}
          </Button>
        </aside>
      </form>
    </main>
  )
}
