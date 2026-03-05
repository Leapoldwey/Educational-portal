
import { Link, LinkProps, useLocation } from 'react-router-dom'
import React from 'react'

interface PreservedLinkProps extends Omit<LinkProps, 'to'> {
  to: string
  preserveState?: boolean
}

export const PreservedLink: React.FC<PreservedLinkProps> = ({ 
  to, 
  preserveState = true, 
  children, 
  ...props 
}) => {
  const location = useLocation()
  
  if (preserveState) {
    const [pathname, query] = to.split('?')
    const resolvedSearch = query ? `?${query}` : location.search
    
    const linkProps = {
      ...props,
      to: {
        pathname,
        search: resolvedSearch,
        state: { from: location }
      }
    } as LinkProps 
    
    return (
      <Link {...linkProps}>
        {children}
      </Link>
    )
  }
  
  return (
    <Link to={to} {...props}>
      {children}
    </Link>
  )
}