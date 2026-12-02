import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { HikeService } from '../../core/hike.service';
import { ParticipationService } from '../../core/participation.service';
import { Trail, TrailUsageReport } from '../../models/api.models';

@Component({
  selector: 'app-reports',
  imports: [FormsModule],
  templateUrl: './reports.html'
})
export class Reports implements OnInit {

  private readonly hikes = inject(HikeService);
  private readonly participation = inject(ParticipationService);

  readonly trails = signal<Trail[]>([]);
  readonly report = signal<TrailUsageReport | null>(null);
  readonly errorMessage = signal('');

  trailId = '';
  from = '';
  to = '';

  ngOnInit(): void {
    this.hikes.listTrails().subscribe({
      next: trails => this.trails.set(trails),
      error: () => this.errorMessage.set('Impossible de charger les sentiers.')
    });
  }

  generate(): void {
    this.errorMessage.set('');
    this.report.set(null);

    this.participation.trailUsage(this.trailId, this.from, this.to).subscribe({
      next: report => this.report.set(report),
      error: error => this.errorMessage.set(
        error.error?.message || 'Impossible de générer le rapport.'
      )
    });
  }
}
