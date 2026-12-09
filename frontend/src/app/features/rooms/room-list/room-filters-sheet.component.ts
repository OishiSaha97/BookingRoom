import { Component, Inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_BOTTOM_SHEET_DATA, MatBottomSheetModule, MatBottomSheetRef } from '@angular/material/bottom-sheet';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatSliderModule } from '@angular/material/slider';

export interface RoomFiltersData {
  minCapacity: number;
  equipmentList: string[];
  sort: string;
}

@Component({
  selector: 'app-room-filters-sheet',
  standalone: true,
  imports: [
    FormsModule,
    MatBottomSheetModule,
    MatButtonModule,
    MatCheckboxModule,
    MatFormFieldModule,
    MatSelectModule,
    MatSliderModule
  ],
  template: `
    <div class="filters-sheet">
      <h3>Filter Rooms</h3>

      <div class="filter-group">
        <label class="filter-label">Minimum Capacity: <strong>{{ minCapacity }}</strong> seats</label>
        <mat-slider min="0" max="200" step="5" discrete class="full-width">
          <input matSliderThumb [(ngModel)]="minCapacity" />
        </mat-slider>
      </div>

      <div class="filter-group">
        <label class="filter-label">Equipment</label>
        <div class="checkbox-row">
          <mat-checkbox [(ngModel)]="hasProjector">Projector</mat-checkbox>
          <mat-checkbox [(ngModel)]="hasAc">AC</mat-checkbox>
          <mat-checkbox [(ngModel)]="hasWhiteboard">Whiteboard</mat-checkbox>
        </div>
      </div>

      <mat-form-field appearance="outline" class="full-width">
        <mat-label>Sort By</mat-label>
        <mat-select [(ngModel)]="sort">
          <mat-option value="name,asc">Name (A → Z)</mat-option>
          <mat-option value="name,desc">Name (Z → A)</mat-option>
          <mat-option value="capacity,desc">Capacity (High → Low)</mat-option>
          <mat-option value="capacity,asc">Capacity (Low → High)</mat-option>
          <mat-option value="building,asc">Building (A → Z)</mat-option>
        </mat-select>
      </mat-form-field>

      <div class="sheet-actions">
        <button mat-button type="button" (click)="clear()">Reset</button>
        <button mat-flat-button color="primary" type="button" (click)="apply()">Apply Filters</button>
      </div>
    </div>
  `,
  styles: [`
    .filters-sheet {
      padding: 16px 8px;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
    .filter-label {
      display: block;
      margin-bottom: 6px;
      font-size: 14px;
    }
    .checkbox-row {
      display: flex;
      flex-wrap: wrap;
      gap: 16px;
    }
    .sheet-actions {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
    }
  `]
})
export class RoomFiltersSheetComponent {
  minCapacity: number;
  hasProjector: boolean;
  hasAc: boolean;
  hasWhiteboard: boolean;
  sort: string;

  constructor(
    private readonly sheetRef: MatBottomSheetRef<RoomFiltersSheetComponent>,
    @Inject(MAT_BOTTOM_SHEET_DATA) data: RoomFiltersData
  ) {
    this.minCapacity = data.minCapacity ?? 0;
    this.hasProjector = data.equipmentList.includes('Projector');
    this.hasAc = data.equipmentList.includes('AC');
    this.hasWhiteboard = data.equipmentList.includes('Whiteboard');
    this.sort = data.sort || 'name,asc';
  }

  clear(): void {
    this.sheetRef.dismiss({ minCapacity: 0, equipmentList: [], sort: 'name,asc' } satisfies RoomFiltersData);
  }

  apply(): void {
    const equipmentList: string[] = [];
    if (this.hasProjector) equipmentList.push('Projector');
    if (this.hasAc) equipmentList.push('AC');
    if (this.hasWhiteboard) equipmentList.push('Whiteboard');
    this.sheetRef.dismiss({ minCapacity: this.minCapacity, equipmentList, sort: this.sort } satisfies RoomFiltersData);
  }
}
