import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-status-chip',
  standalone: true,
  imports: [CommonModule],
  template: `
    <span class="status-chip" [ngClass]="getStatusClass()">
      {{ formatStatus() }}
    </span>
  `,
  styles: [`
    .status-chip {
      display: inline-block;
      padding: 4px 12px;
      border-radius: 16px;
      font-size: 12px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.03em;
    }
    .status-pending { background-color: var(--cb-pending-bg, #fef3c7); color: var(--cb-pending-fg, #92400e); }
    .status-approved { background-color: var(--cb-approved-bg, #d1fae5); color: var(--cb-approved-fg, #065f46); }
    .status-rejected { background-color: var(--cb-rejected-bg, #fee2e2); color: var(--cb-rejected-fg, #991b1b); }
    .status-cancelled { background-color: var(--cb-cancelled-bg, #f1f5f9); color: var(--cb-cancelled-fg, #475569); }
  `]
})
export class StatusChipComponent {
  @Input({ required: true }) status!: string;

  formatStatus(): string {
    return this.status.charAt(0) + this.status.slice(1).toLowerCase();
  }

  getStatusClass(): string {
    switch (this.status) {
      case 'PENDING': return 'status-pending';
      case 'APPROVED': return 'status-approved';
      case 'REJECTED': return 'status-rejected';
      case 'CANCELLED': return 'status-cancelled';
      default: return '';
    }
  }
}
