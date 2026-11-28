import React from 'react';
import './Table.css';

export interface Column<T> {
  key: string;
  header: React.ReactNode;
  render?: (item: T) => React.ReactNode;
  align?: 'left' | 'center' | 'right';
  width?: string;
}

export interface TableProps<T> {
  columns: Column<T>[];
  data: T[];
  keyExtractor: (item: T, index: number) => string | number;
  emptyMessage?: string;
  loading?: boolean;
}

export function Table<T>({
  columns,
  data,
  keyExtractor,
  emptyMessage = 'No records found 🌸',
  loading = false,
}: TableProps<T>) {
  if (loading) {
    return (
      <div className="cute-table-loading">
        <span className="cute-table-spinner" />
        <p>Gathering fresh telemetry...</p>
      </div>
    );
  }

  if (data.length === 0) {
    return (
      <div className="cute-table-empty">
        <span className="cute-table-empty__icon">✨</span>
        <p>{emptyMessage}</p>
      </div>
    );
  }

  return (
    <div className="cute-table-wrapper">
      <table className="cute-table">
        <thead>
          <tr>
            {columns.map((col) => (
              <th
                key={col.key}
                style={{ textAlign: col.align || 'left', width: col.width }}
              >
                {col.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {data.map((item, index) => (
            <tr key={keyExtractor(item, index)}>
              {columns.map((col) => (
                <td key={col.key} style={{ textAlign: col.align || 'left' }}>
                  {col.render ? col.render(item) : (item as any)[col.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
