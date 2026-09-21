import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Elements, PaymentElement, useElements, useStripe } from '@stripe/react-stripe-js'
import { loadStripe } from '@stripe/stripe-js'
import type { StripePaymentElementChangeEvent } from '@stripe/stripe-js'
import Button from '../../components/button/Button'
import Input from '../../components/input/Input'
import { useAuth } from '../../context/useAuth'
import { useCart } from '../../context/useCart'
import { getAddresses } from '../../api/addressApi'
import { getCountries } from '../../api/countryApi'
import { getUserProfile } from '../../api/userApi'
import { createPaymentIntent, getDeliveryOptions, getOrder, placeOrder } from '../../api/orderApi'
import type { CountryPhone } from '../../api/countryApi'
import type { Address } from '../../types/address'
import type { CheckoutAddressInput, DeliveryOption, Order, PaymentMethod } from '../../types/order'
import './Checkout.css'

const POSTAL_CODE_PATTERN = /^[A-Za-z0-9][A-Za-z0-9 -]{1,11}$/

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

type ConfirmCardPayment = () => Promise<string>

const stripePublishableKey = import.meta.env.VITE_STRIPE_PUBLISHABLE_KEY
const stripePromise = stripePublishableKey ? loadStripe(stripePublishableKey) : null

function StripePaymentFields({
  paymentClientSecret,
  onConfirmReady,
  onValidityChange,
}: {
  paymentClientSecret: string
  onConfirmReady: (confirm: ConfirmCardPayment | null) => void
  onValidityChange: (nextState: { complete: boolean; error: string }) => void
}) {
  const stripe = useStripe()
  const elements = useElements()

  useEffect(() => {
    onConfirmReady(async () => {
      if (!stripe || !elements) {
        throw new Error('The secure payment form is still loading.')
      }

      const { error, paymentIntent } = await stripe.confirmPayment({
        elements,
        redirect: 'if_required',
      })

      const resolvedPaymentIntent =
        paymentIntent ?? (await stripe.retrievePaymentIntent(paymentClientSecret)).paymentIntent

      if (!resolvedPaymentIntent?.id) {
        throw new Error(error?.message || 'Your card payment could not be completed.')
      }

      return resolvedPaymentIntent.id
    })

    return () => {
      onConfirmReady(null)
      onValidityChange({ complete: false, error: '' })
    }
  }, [elements, onConfirmReady, onValidityChange, paymentClientSecret, stripe])

  const handleChange = (event: StripePaymentElementChangeEvent) => {
    onValidityChange({
      complete: event.complete,
      error: '',
    })
  }

  return <PaymentElement onChange={handleChange} />
}

function normalizeShippingAddress(address: CheckoutAddressInput): CheckoutAddressInput {
  return {
    firstName: address.firstName.trim(),
    lastName: address.lastName.trim(),
    companyName: address.companyName?.trim() || '',
    addressLine1: address.addressLine1.trim(),
    addressLine2: address.addressLine2?.trim() || '',
    city: address.city.trim(),
    state: address.state?.trim() || '',
    postalCode: address.postalCode.trim(),
    countryCode: address.countryCode.trim().toUpperCase(),
    phone: address.phone?.trim() || '',
  }
}

function validateShippingAddress(address: CheckoutAddressInput, countries: CountryPhone[]): string | null {
  const normalized = normalizeShippingAddress(address)

  if (!normalized.firstName) return 'First name is required.'
  if (normalized.firstName.length > 100) return 'First name must be at most 100 characters.'
  if (!normalized.lastName) return 'Last name is required.'
  if (normalized.lastName.length > 100) return 'Last name must be at most 100 characters.'
  if (normalized.companyName && normalized.companyName.length > 120) return 'Company name must be at most 120 characters.'
  if (!normalized.addressLine1) return 'Address line 1 is required.'
  if (normalized.addressLine1.length > 160) return 'Address line 1 must be at most 160 characters.'
  if (normalized.addressLine2 && normalized.addressLine2.length > 160) return 'Address line 2 must be at most 160 characters.'
  if (!normalized.city) return 'City is required.'
  if (normalized.city.length > 100) return 'City must be at most 100 characters.'
  if (normalized.state && normalized.state.length > 100) return 'State must be at most 100 characters.'
  if (!POSTAL_CODE_PATTERN.test(normalized.postalCode)) return 'Enter a valid postal code.'
  if (!normalized.countryCode || !countries.some((country) => country.code === normalized.countryCode)) {
    return 'Select a valid country.'
  }

  return null
}

export default function Checkout() {
  const { token, isAuthenticated } = useAuth()
  const { cart, clearCart, refreshCart } = useCart()
  const navigate = useNavigate()

  const [addresses, setAddresses] = useState<Address[]>([])
  const [loadingAddresses, setLoadingAddresses] = useState(true)
  const [selectedAddressId, setSelectedAddressId] = useState<number | 'new'>('new')
  const [shippingAddress, setShippingAddress] = useState<CheckoutAddressInput>(emptyShippingAddress)
  const [countries, setCountries] = useState<CountryPhone[]>([])
  const [phoneCountryCode, setPhoneCountryCode] = useState('')
  const [profilePhoneNumber, setProfilePhoneNumber] = useState<string | null>(null)

  const [contactEmail, setContactEmail] = useState('')
  const [contactPhone, setContactPhone] = useState('')

  const [deliveryOptions, setDeliveryOptions] = useState<DeliveryOption[]>([])
  const [selectedDeliveryOptionId, setSelectedDeliveryOptionId] = useState('')
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('card')
  const [paymentClientSecret, setPaymentClientSecret] = useState<string | null>(null)
  const [loadingPayment, setLoadingPayment] = useState(false)
  const [paymentFormError, setPaymentFormError] = useState('')
  const [paymentDetailsComplete, setPaymentDetailsComplete] = useState(false)
  const [paymentDetailsError, setPaymentDetailsError] = useState('')
  const [confirmCardPayment, setConfirmCardPayment] = useState<ConfirmCardPayment | null>(null)

  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [order, setOrder] = useState<Order | null>(null)
  const selectedDeliveryOption = deliveryOptions.find((option) => option.id === selectedDeliveryOptionId) ?? null
  const shippingCost = selectedDeliveryOption ? Number(selectedDeliveryOption.price) : 0
  const orderTotal = Number(cart.subtotal) + shippingCost

  useEffect(() => {
    if (!isAuthenticated) {
      setAddresses([])
      setSelectedAddressId('new')
      setLoadingAddresses(false)
      return
    }

    getUserProfile(token)
      .then((profile) => {
        setContactEmail(profile.email ?? '')
        setProfilePhoneNumber(profile.phoneNumber ?? null)
        setShippingAddress((current) => ({
          ...current,
          firstName: current.firstName || profile.firstName || '',
          lastName: current.lastName || profile.lastName || '',
        }))
      })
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
  }, [isAuthenticated, token])

  useEffect(() => {
    getDeliveryOptions()
      .then((data) => {
        setDeliveryOptions(data)
        if (data[0] && !selectedDeliveryOptionId) {
          setSelectedDeliveryOptionId(data[0].id)
        }
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : 'Could not load delivery options.')
      })
  }, [selectedDeliveryOptionId])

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

  useEffect(() => {
    if (!profilePhoneNumber) {
      return
    }

    const digits = profilePhoneNumber.replace(/\D/g, '')
    if (!digits) {
      setProfilePhoneNumber(null)
      return
    }

    const trimmedPhone = profilePhoneNumber.trim()
    if (trimmedPhone.startsWith('+')) {
      if (countries.length === 0) {
        return
      }

      const matchedCountry = [...countries]
        .sort((left, right) => right.dialCode.length - left.dialCode.length)
        .find((country) => digits.startsWith(country.dialCode.replace(/\D/g, '')))

      if (matchedCountry) {
        const countryDigits = matchedCountry.dialCode.replace(/\D/g, '')
        setPhoneCountryCode((current) => current || matchedCountry.code)
        setContactPhone((current) => current || digits.slice(countryDigits.length))
        setProfilePhoneNumber(null)
        return
      }
    }

    setContactPhone((current) => current || digits)
    setProfilePhoneNumber(null)
  }, [countries, profilePhoneNumber])

  useEffect(() => {
    let cancelled = false
    const loadPaymentIntent = async () => {
      if (cart.items.length === 0 || paymentMethod !== 'card') {
        setPaymentClientSecret(null)
        setPaymentFormError('')
        setPaymentDetailsComplete(false)
        setPaymentDetailsError('')
        setLoadingPayment(false)
        return
      }
      if (!selectedDeliveryOptionId) {
        setPaymentClientSecret(null)
        setPaymentFormError('')
        setPaymentDetailsComplete(false)
        setPaymentDetailsError('')
        setLoadingPayment(false)
        return
      }

      setLoadingPayment(true)
      setPaymentClientSecret(null)
      setPaymentFormError('')
      setPaymentDetailsComplete(false)
      setPaymentDetailsError('')

      try {
        const { clientSecret } = await createPaymentIntent(token, selectedDeliveryOptionId)
        if (!cancelled) {
          setPaymentClientSecret(clientSecret)
        }
      } catch (err) {
        if (!cancelled) {
          setPaymentFormError(err instanceof Error ? err.message : 'Could not load the secure payment form.')
        }
      } finally {
        if (!cancelled) {
          setLoadingPayment(false)
        }
      }
    }

    void loadPaymentIntent()

    return () => {
      cancelled = true
    }
  }, [cart.items, paymentMethod, selectedDeliveryOptionId, token])

  const updateShippingField = (field: keyof CheckoutAddressInput, value: string) => {
    setShippingAddress((current) => ({ ...current, [field]: value }))
  }

  const selectedPhoneCountry = countries.find((country) => country.code === phoneCountryCode)
  const phoneNumber = (value: string) =>
    value && selectedPhoneCountry ? `+${selectedPhoneCountry.dialCode.replace(/\D/g, '')}${value}` : value || undefined

  const waitForResolvedOrder = useCallback(
    async (initialOrder: Order) => {
      let currentOrder = initialOrder

      if (!isAuthenticated) {
        return currentOrder
      }

      for (let attempt = 0; attempt < 5 && currentOrder.status === 'PENDING_PAYMENT'; attempt += 1) {
        await new Promise((resolve) => window.setTimeout(resolve, 500))
        try {
          currentOrder = await getOrder(token, initialOrder.id)
        } catch {
          return currentOrder
        }
      }

      return currentOrder
    },
    [isAuthenticated, token],
  )

  const handleConfirmReady = useCallback((confirm: ConfirmCardPayment | null) => {
    setConfirmCardPayment(() => confirm)
  }, [])

  const handlePaymentValidityChange = useCallback((nextState: { complete: boolean; error: string }) => {
    setPaymentDetailsComplete(nextState.complete)
    setPaymentDetailsError(nextState.error)
  }, [])

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!event.currentTarget.checkValidity()) {
      event.currentTarget.reportValidity()
      return
    }

    const normalizedShippingAddress = normalizeShippingAddress(shippingAddress)
    if (selectedAddressId === 'new') {
      const shippingValidationError = validateShippingAddress(normalizedShippingAddress, countries)
      if (shippingValidationError) {
        setError(shippingValidationError)
        setShippingAddress(normalizedShippingAddress)
        return
      }
    }

    if (paymentMethod === 'card' && !paymentDetailsComplete) {
      setError(paymentDetailsError || 'Complete a valid card number, CVC, and expiry date before placing the order.')
      return
    }
    setSubmitting(true)
    setError('')

    try {
      const paymentIntentId =
        paymentMethod === 'card'
          ? await (confirmCardPayment
              ? confirmCardPayment()
              : Promise.reject(new Error('The secure payment form is still loading.')))
          : undefined
      const placedOrder = await placeOrder(token, {
        contactEmail,
        contactPhone: phoneNumber(contactPhone),
        addressId: selectedAddressId === 'new' ? undefined : selectedAddressId,
        shippingAddress:
          selectedAddressId === 'new'
            ? { ...normalizedShippingAddress, phone: undefined }
            : undefined,
        shippingMethodId: selectedDeliveryOptionId || undefined,
        paymentMethod,
        paymentIntentId,
      })
      const resolvedOrder = await waitForResolvedOrder(placedOrder)
      setOrder(resolvedOrder)
      if (resolvedOrder.status === 'PAYMENT_SUCCESSFUL') {
        await clearCart()
      } else {
        await refreshCart()
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not place the order.')
    } finally {
      setSubmitting(false)
    }
  }

  if (order) {
    const paymentSuccessful = order.status === 'PAYMENT_SUCCESSFUL'
    const paymentFailed = order.status === 'PAYMENT_FAILED'
    const paymentPending = order.status === 'PENDING_PAYMENT'
    const deliveryWindow =
      order.estimatedDeliveryFrom && order.estimatedDeliveryTo
        ? `${order.estimatedDeliveryFrom} - ${order.estimatedDeliveryTo}`
        : null

    return (
      <main className="checkout-page">
        <div className="checkout-confirmation">
          <h1>
            {paymentSuccessful
              ? 'Thank you for your order!'
              : paymentFailed
                ? 'Your payment was not completed.'
                : 'Your payment is processing.'}
          </h1>
          <p>
            Order <strong>{order.orderNumber}</strong>{' '}
            {paymentSuccessful
              ? `has been placed and a confirmation was sent to ${order.contactEmail}.`
              : paymentFailed
                ? `was created, but the payment failed. A payment update was sent to ${order.contactEmail}.`
                : `is waiting for payment confirmation. We will email ${order.contactEmail} when the payment is finalized.`}
          </p>
          {paymentFailed && order.paymentFailureMessage && <p className="checkout-payment-error">{order.paymentFailureMessage}</p>}

          <div className="checkout-confirmation-meta">
            <div>
              <span>Reference number</span>
              <strong>{order.orderNumber}</strong>
            </div>
            {deliveryWindow && (
              <div>
                <span>Estimated delivery</span>
                <strong>{deliveryWindow}</strong>
              </div>
            )}
          </div>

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
          {paymentPending && <p>Your bank or card issuer has not completed the payment yet.</p>}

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
          <section className="checkout-section checkout-customer-mode">
            <h2>{isAuthenticated ? 'Signed-in checkout' : 'Guest checkout'}</h2>
            <p>
              {isAuthenticated
                ? 'Your order will use your account session, saved addresses, and order history.'
                : 'You can place this order without signing in. Enter your contact and shipping details below.'}
            </p>
          </section>

          <section className="checkout-section">
            <h2>Contact information</h2>
            <div className="checkout-field-grid">
              <Input
                label="First name"
                id="contact-first-name"
                required
                maxLength={100}
                value={shippingAddress.firstName}
                onChange={(e) => updateShippingField('firstName', e.target.value)}
              />
              <Input
                label="Last name"
                id="contact-last-name"
                required
                maxLength={100}
                value={shippingAddress.lastName}
                onChange={(e) => updateShippingField('lastName', e.target.value)}
              />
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
                  label="Company (optional)"
                  id="shipping-company"
                  maxLength={120}
                  value={shippingAddress.companyName}
                  onChange={(e) => updateShippingField('companyName', e.target.value)}
                />
                <Input
                  label="Address line 1"
                  id="shipping-address-1"
                  required
                  maxLength={160}
                  value={shippingAddress.addressLine1}
                  onChange={(e) => updateShippingField('addressLine1', e.target.value)}
                />
                <Input
                  label="Address line 2 (optional)"
                  id="shipping-address-2"
                  maxLength={160}
                  value={shippingAddress.addressLine2}
                  onChange={(e) => updateShippingField('addressLine2', e.target.value)}
                />
                <Input
                  label="City"
                  id="shipping-city"
                  required
                  maxLength={100}
                  value={shippingAddress.city}
                  onChange={(e) => updateShippingField('city', e.target.value)}
                />
                <Input
                  label="State (optional)"
                  id="shipping-state"
                  maxLength={100}
                  value={shippingAddress.state}
                  onChange={(e) => updateShippingField('state', e.target.value)}
                />
                <Input
                  label="Postal code"
                  id="shipping-postal-code"
                  required
                  maxLength={12}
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
            <h2>Shipping</h2>
            <div className="checkout-payment-options">
              {deliveryOptions.map((option) => (
                <label key={option.id} className="checkout-address-option">
                  <input
                    type="radio"
                    name="delivery-option"
                    checked={selectedDeliveryOptionId === option.id}
                    onChange={() => setSelectedDeliveryOptionId(option.id)}
                  />
                  <span>
                    <strong>{option.name}</strong>
                    <small>
                      {option.description || `${option.estimatedDaysMin}-${option.estimatedDaysMax} business days`} • ${Number(option.price).toFixed(2)}
                    </small>
                  </span>
                </label>
              ))}
            </div>
          </section>

          <section className="checkout-section">
            <h2>Payment</h2>
            <div className="checkout-payment-options">
              <label className="checkout-address-option">
                <input
                  type="radio"
                  name="payment-method"
                  checked={paymentMethod === 'card'}
                  onChange={() => setPaymentMethod('card')}
                />
                <span>
                  <strong>Stripe card payment</strong>
                  <small>Pay now with the secure Stripe card form.</small>
                </span>
              </label>
            </div>

            {paymentMethod === 'card' && (
              !stripePromise ? (
                <p className="checkout-error">Card payments are not configured.</p>
              ) : deliveryOptions.length === 0 ? (
                <p className="checkout-error">No delivery options are available right now.</p>
              ) : !selectedDeliveryOptionId ? (
                <p>Select a delivery option to load the secure payment form.</p>
              ) : loadingPayment ? (
                <p>Loading secure payment form...</p>
              ) : paymentFormError ? (
                <p className="checkout-error">{paymentFormError}</p>
              ) : paymentClientSecret ? (
                <Elements stripe={stripePromise} options={{ clientSecret: paymentClientSecret }}>
                  <StripePaymentFields
                    paymentClientSecret={paymentClientSecret}
                    onConfirmReady={handleConfirmReady}
                    onValidityChange={handlePaymentValidityChange}
                  />
                </Elements>
              ) : (
                <p>Preparing secure payment form...</p>
              )
            )}

            {!loadingPayment && paymentClientSecret && !paymentFormError && (
              paymentDetailsError ? (
                <p className="checkout-error">{paymentDetailsError}</p>
              ) : !paymentDetailsComplete ? (
                <p>Enter a complete card number, a 3-digit CVC, and a valid future expiry date to place the order.</p>
              ) : null
            )}
          </section>

          {error && <p className="checkout-error">{error}</p>}
        </div>

        <aside className="checkout-summary">
          <h2>Order summary</h2>
          <div className="checkout-summary-mode">
            <span>Checkout mode</span>
            <strong>{isAuthenticated ? 'Signed in' : 'Guest'}</strong>
          </div>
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
          <div className="checkout-summary-breakdown">
            <div>
              <span>Subtotal</span>
              <span>{cart.currency} {cart.subtotal.toFixed(2)}</span>
            </div>
            <div>
              <span>Shipping</span>
              <span>{cart.currency} {shippingCost.toFixed(2)}</span>
            </div>
            <div>
              <span>Payment</span>
              <span>Stripe card</span>
            </div>
          </div>
          <div className="checkout-summary-total">
            <span>Total</span>
            <span>
              {cart.currency} {orderTotal.toFixed(2)}
            </span>
          </div>
          <Button
            type="submit"
            disabled={
              submitting ||
              !selectedDeliveryOptionId ||
              (paymentMethod === 'card' && (!paymentClientSecret || !paymentDetailsComplete))
            }
          >
            {submitting ? 'Placing order...' : 'Place order'}
          </Button>
        </aside>
      </form>
    </main>
  )
}
