import React from 'react';
import './Badge.css';

export interface BadgeProps {
  children: React.ReactNode;
  variant?: 'mint' | 'butter' | 'coral' | 'lavender' | 'blue' | 'pink';
  dot?: boolean;
  className?: string;
  size?: 'sm' | 'md';
}

export const Badge: React.FC<BadgeProps> = ({
  children,
  variant = 'mint',
  dot = false,
  className = '',
  size = 'md',
}) => {
  return (
    <span className={`cute-badge cute-badge--${variant} cute-badge--${size} ${className}`}>
      {dot && <span className="cute-badge__dot" />}
      <span>{children}</span>
    </span>
  );
};
