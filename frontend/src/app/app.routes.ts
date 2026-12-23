import { Routes } from '@angular/router';
import { PrestamosComponent } from './prestamos/prestamos.component';

export const routes: Routes = [
  { path: '', redirectTo: 'prestamos', pathMatch: 'full' },
  { path: 'prestamos', component: PrestamosComponent },
  { path: '**', redirectTo: 'prestamos' }
];
