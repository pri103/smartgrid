import React from 'react';
import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { Button } from '../components/Button';
import { Badge } from '../components/Badge';
import { Input } from '../components/Input';
import { Modal } from '../components/Modal';
import { EmptyState } from '../components/EmptyState';

describe('UI Component Library', () => {
  describe('Button Component', () => {
    it('renders with children and responds to click events', () => {
      const handleClick = vi.fn();
      render(<Button onClick={handleClick}>Click Me</Button>);

      const btn = screen.getByRole('button', { name: /click me/i });
      expect(btn).toBeInTheDocument();
      fireEvent.click(btn);
      expect(handleClick).toHaveBeenCalledTimes(1);
    });

    it('disables button when disabled or loading prop is provided', () => {
      const { rerender } = render(<Button disabled>Disabled</Button>);
      expect(screen.getByRole('button')).toBeDisabled();

      rerender(<Button loading>Loading</Button>);
      expect(screen.getByRole('button')).toBeDisabled();
      expect(document.querySelector('.cute-btn__spinner')).toBeInTheDocument();
    });

    it('renders different pastel variants', () => {
      const { container } = render(<Button variant="danger">Delete</Button>);
      expect(container.firstChild).toHaveClass('cute-btn--danger');
    });
  });

  describe('Badge Component', () => {
    it('renders text with status variant and dot', () => {
      const { container } = render(
        <Badge variant="mint" dot>
          Active
        </Badge>
      );
      expect(screen.getByText('Active')).toBeInTheDocument();
      expect(container.querySelector('.cute-badge__dot')).toBeInTheDocument();
      expect(container.firstChild).toHaveClass('cute-badge--mint');
    });
  });

  describe('Input Component', () => {
    it('renders label, hint, and handles value change', () => {
      const handleChange = vi.fn();
      render(
        <Input
          label="Test Label"
          placeholder="Type here"
          hint="Helper info"
          onChange={handleChange}
        />
      );

      expect(screen.getByLabelText('Test Label')).toBeInTheDocument();
      expect(screen.getByText('Helper info')).toBeInTheDocument();

      const input = screen.getByPlaceholderText('Type here');
      fireEvent.change(input, { target: { value: 'Hello' } });
      expect(handleChange).toHaveBeenCalled();
    });

    it('displays error message when error prop is present', () => {
      render(<Input label="Username" error="Username is required" />);
      expect(screen.getByText(/Username is required/)).toBeInTheDocument();
      expect(document.querySelector('.cute-field--error')).toBeInTheDocument();
    });
  });

  describe('Modal Component', () => {
    it('does not render when isOpen is false', () => {
      render(
        <Modal isOpen={false} onClose={() => {}} title="Test Modal">
          <p>Hidden Content</p>
        </Modal>
      );
      expect(screen.queryByText('Hidden Content')).not.toBeInTheDocument();
    });

    it('renders content and calls onClose when close button clicked', () => {
      const handleClose = vi.fn();
      render(
        <Modal isOpen={true} onClose={handleClose} title="Active Modal">
          <p>Visible Content</p>
        </Modal>
      );

      expect(screen.getByText('Active Modal')).toBeInTheDocument();
      expect(screen.getByText('Visible Content')).toBeInTheDocument();

      const closeBtn = screen.getByRole('button', { name: /close modal/i });
      fireEvent.click(closeBtn);
      expect(handleClose).toHaveBeenCalledTimes(1);
    });
  });

  describe('EmptyState Component', () => {
    it('renders emoji, title, description, and triggers action', () => {
      const handleAction = vi.fn();
      render(
        <EmptyState
          icon="🌸"
          title="No Data"
          description="Everything is quiet."
          actionText="Add Item"
          onAction={handleAction}
        />
      );

      expect(screen.getByText('No Data')).toBeInTheDocument();
      expect(screen.getByText('Everything is quiet.')).toBeInTheDocument();
      const actionBtn = screen.getByRole('button', { name: /add item/i });
      fireEvent.click(actionBtn);
      expect(handleAction).toHaveBeenCalledTimes(1);
    });
  });
});
