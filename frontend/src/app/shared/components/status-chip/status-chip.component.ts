import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatChipsModule } from '@angular/material/chips';

@Component({
  selector: 'app-status-chip',
  standalone: true,
  imports: [CommonModule, MatChipsModule],
  template: `
    <span class="status-chip" [ngClass]="getStatusClass()">
      {{ formatStatus() }}
    </span>
  `,
  styles: [`
    .status-chip {
      padding: 4px 12px;
      border-radius: 16px;
      font-size: 12px;
      font-weight: 600;
      text-transform: uppercase;
    }
    .status-pending { background-color: #fbd38d; color: #975a16; }
    .status-approved { background-color: #68d391; color: #22543d; }
    .status-rejected { background-color: #fc8181; color: #742a2a; }
    .status-cancelled { background-color: #cbd5e0; color: #4a5568; }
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