import type { InputHTMLAttributes } from 'react'

type CheckboxInputProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'type'> & {
  label: string
}

function CheckboxInput({ label, className = '', ...props }: CheckboxInputProps) {
  return (
    <label className={className}>
      <input type="checkbox" {...props} />
      <span>{label}</span>
    </label>
  )
}

export default CheckboxInput