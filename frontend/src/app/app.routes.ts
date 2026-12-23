import { Routes } from '@angular/router';
import { PrestamosComponent } from './prestamos/prestamos.component';
import { CsvImportComponent } from './csv-import/csv-import.component';

export const routes: Routes = [
  { path: '', redirectTo: 'prestamos', pathMatch: 'full' },
  { path: 'prestamos', component: PrestamosComponent },
  { path: 'carga-csv', component: CsvImportComponent },
  { path: '**', redirectTo: 'prestamos' }
];
