import { Routes } from '@angular/router';
import { ReservasComponent } from './reservas/reservas.component';

export const routes: Routes = [
  { path: '', redirectTo: 'reservas', pathMatch: 'full' },
  { path: 'reservas', component: ReservasComponent },
  { path: '**', redirectTo: 'reservas' }
];
