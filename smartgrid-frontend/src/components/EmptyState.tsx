import React from 'react';
import { Button } from './Button';
import './EmptyState.css';

export interface EmptyStateProps {
  icon?: string;
  title: string;
  description: string;
  actionText?: string;
  onAction?: () => void;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  icon = '🌸',
  title,
  description,
  actionText,
  onAction,
}) => {
  return (
    <div className="cute-empty-state">
      <div className="cute-empty-state__icon-box">
        <span className="cute-empty-state__emoji">{icon}</span>
      </div>
      <h3 className="cute-empty-state__title">{title}</h3>
      <p className="cute-empty-state__desc">{description}</p>
      {actionText && onAction && (
        <Button variant="primary" size="md" onClick={onAction} className="cute-empty-state__action">
          {actionText}
        </Button>
      )}
    </div>
  );
};
