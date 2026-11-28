import React from 'react';
import './Card.css';

export interface CardProps {
  title?: React.ReactNode;
  subtitle?: React.ReactNode;
  action?: React.ReactNode;
  icon?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
  badge?: React.ReactNode;
  onClick?: () => void;
  hoverable?: boolean;
}

export const Card: React.FC<CardProps> = ({
  title,
  subtitle,
  action,
  icon,
  badge,
  children,
  className = '',
  onClick,
  hoverable = false,
}) => {
  return (
    <div
      className={`cute-card-box ${hoverable ? 'cute-card-box--hoverable' : ''} ${className}`}
      onClick={onClick}
    >
      {(title || action || icon || badge) && (
        <div className="cute-card-box__header">
          <div className="cute-card-box__title-group">
            {icon && <span className="cute-card-box__icon">{icon}</span>}
            <div>
              {title && <h3 className="cute-card-box__title">{title}</h3>}
              {subtitle && <p className="cute-card-box__subtitle">{subtitle}</p>}
            </div>
            {badge && <span className="cute-card-box__badge">{badge}</span>}
          </div>
          {action && <div className="cute-card-box__action">{action}</div>}
        </div>
      )}
      <div className="cute-card-box__body">{children}</div>
    </div>
  );
};
