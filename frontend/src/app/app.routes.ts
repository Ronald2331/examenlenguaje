import { Routes } from '@angular/router';
import { HospedajesComponent } from './hospedajes/hospedajes.component';
import { CsvImportComponent } from './csv-import/csv-import.component';

export const routes: Routes = [
  { path: '', redirectTo: 'hospedajes', pathMatch: 'full' },
  { path: 'hospedajes', component: HospedajesComponent },
  { path: 'carga-csv', component: CsvImportComponent },
  { path: '**', redirectTo: 'hospedajes' }
];
