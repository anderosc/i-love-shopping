import type { InputHTMLAttributes } from 'react'

type InputProps = InputHTMLAttributes<HTMLInputElement> & {
  label: string
}

function Input({ label, id, ...props }: InputProps) {
  return (
    <label className="form-field" htmlFor={id}>
      {label}
      <input id={id} {...props} />
    </label>
  )
}

export default Input
