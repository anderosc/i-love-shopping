import { Link, type LinkProps } from 'react-router-dom'
import './LinkButton.css'

type LinkButtonProps = LinkProps & {
  variant?: 'primary' | 'secondary'
}

function LinkButton({ variant = 'primary', className = '', ...props }: LinkButtonProps) {
  return (
    <Link
      className={`link-button ${variant}-link-button ${className}`.trim()}
      {...props}
    />
  )
}

export default LinkButton
