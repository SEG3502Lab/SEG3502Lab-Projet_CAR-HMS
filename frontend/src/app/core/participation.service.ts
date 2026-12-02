import { Injectable, inject } from '@angular/core';
import { HttpParams } from '@angular/common/http';

import { ApiService } from './api.service';

import {
  MemberHike,
  SchedulerRun,
  TrailUsageReport
} from '../models/api.models';

@Injectable({
  providedIn: 'root'
})
export class ParticipationService {

  private readonly api = inject(ApiService);

  list() {
    return this.api.get<MemberHike[]>('/hikes/member');
  }

  signUp(hikeId: string) {
    return this.api.post<{ signUpId: string }>(`/hikes/${hikeId}/signups`, {});
  }

  cancelSignUp(signUpId: string) {
    return this.api.delete<void>(`/signups/${signUpId}`);
  }

  cancelHike(hikeId: string, reason: string) {
    return this.api.post<void>(`/hikes/${hikeId}/cancellation`, { reason });
  }

  closeHike(hikeId: string) {
    return this.api.post<void>(`/admin/hikes/${hikeId}/close`, {});
  }

  sendReminder(hikeId: string) {
    return this.api.post<void>(`/admin/hikes/${hikeId}/reminder`, {});
  }

  runScheduler() {
    return this.api.post<SchedulerRun>('/admin/scheduler/run', {});
  }

  trailUsage(trailId: string, from: string, to: string) {
    const params = new HttpParams()
      .set('trailId', trailId)
      .set('from', from)
      .set('to', to);

    return this.api.get<TrailUsageReport>('/admin/reports/trail-usage', params);
  }
}
