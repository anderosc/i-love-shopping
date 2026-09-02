import type { ButtonHTMLAttributes } from 'react'

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'google'
}

function Button({ variant = 'primary', className = '', ...props }: ButtonProps) {
  return <button className={`app-button ${variant}-button ${className}`.trim()} {...props} />
}

export default Button
