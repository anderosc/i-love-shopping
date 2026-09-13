import { apiUrl } from '../config/apiconfig'

export interface CountryPhone {
  name: string
  dialCode: string
  code: string
}

export async function getCountries(): Promise<CountryPhone[]> {
  const response = await fetch(apiUrl('/api/countries'))
  if (!response.ok) {
    throw new Error(`Failed to load countries (${response.status})`)
  }
  return response.json()
}
