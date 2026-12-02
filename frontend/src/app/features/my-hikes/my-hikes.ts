import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';

import { AuthService } from '../../core/auth.service';
import { ParticipationService } from '../../core/participation.service';
import { MemberHike } from '../../models/api.models';

@Component({
  selector: 'app-my-hikes',
  imports: [DatePipe, FormsModule],
  templateUrl: './my-hikes.html',
  styleUrl: './my-hikes.css'
})
export class MyHikes implements OnInit {

  private readonly participation = inject(ParticipationService);

  readonly auth = inject(AuthService);

  readonly hikes = signal<MemberHike[]>([]);
  readonly saving = signal(false);
  readonly errorMessage = signal('');
  readonly successMessage = signal('');

  /** Randonnée en attente de confirmation d'inscription ou d'annulation. */
  readonly confirming = signal('');
  readonly cancelling = signal('');

  reason = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.participation.list().subscribe({
      next: hikes => this.hikes.set(hikes),
      error: () => this.errorMessage.set('Impossible de charger les randonnées.')
    });
  }

  signUp(hike: MemberHike): void {
    this.run(
      this.participation.signUp(hike.hikeId),
      hike.remainingSpots > 0
        ? 'Inscription confirmée. Un courriel vous a été envoyé.'
        : 'Vous êtes sur la liste d’attente. Votre position vous est envoyée par courriel.'
    );
  }

  cancelSignUp(hike: MemberHike): void {
    this.run(this.participation.cancelSignUp(hike.signUpId!), 'Inscription annulée.');
  }

  cancelHike(hike: MemberHike): void {
    this.run(
      this.participation.cancelHike(hike.hikeId, this.reason),
      'Randonnée annulée. Les inscrits sont avisés par courriel.'
    );
  }

  closeHike(hike: MemberHike): void {
    this.run(this.participation.closeHike(hike.hikeId), 'Randonnée fermée.');
  }

  sendReminder(hike: MemberHike): void {
    this.run(this.participation.sendReminder(hike.hikeId), 'Rappel envoyé aux participants.');
  }

  runScheduler(): void {
    this.run(this.participation.runScheduler(), 'Planificateur exécuté.');
  }

  private run(action: Observable<unknown>, success: string): void {
    this.saving.set(true);
    this.errorMessage.set('');
    this.successMessage.set('');

    action.subscribe({
      next: () => {
        this.successMessage.set(success);
        this.finish();
      },
      error: error => {
        this.errorMessage.set(error.error?.message || 'L’opération a échoué.');
        this.finish();
      }
    });
  }

  private finish(): void {
    this.saving.set(false);
    this.confirming.set('');
    this.cancelling.set('');
    this.reason = '';
    this.load();
  }
}
