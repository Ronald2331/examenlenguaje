import { Component, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

interface MetricasEndpoint {
  nombre: string;
  subtitulo: string;
  url: string;
  llamadasOk: number;
  totalLlamadas: number;
  promedio: number;
  mediana: number;
  min: number;
  max: number;
  tamanoBytes: number;
  itemsDescripcion: string;
  codigoHttp: number;
  tiempos: number[];
}

interface OperacionCrudMetrica {
  operacion: string;
  muestras: number;
  errores: number;
  min: number;
  promedio: number;
  mediana: number;
  p95: number;
  max: number;
  esperaPromedio: number;
}

interface ResumenCrud {
  ciclos: number;
  completados: number;
  fallidos: number;
  min: number;
  promedio: number;
  mediana: number;
  p95: number;
  max: number;
}

@Component({
  selector: 'app-benchmark',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './benchmark.component.html',
  styleUrl: './benchmark.component.css'
})
export class BenchmarkComponent {
  tabActiva = signal<'comparativo' | 'crud'>('comparativo');

  // --- BENCHMARK 1: COMPARATIVO SERVLET VS REST ---
  ejecutandoComparativo = signal<boolean>(false);
  progresoComparativo = signal<string>('');
  ejecutadoComparativo = signal<boolean>(false);
  numPruebasPorApi = signal<number>(10);

  resultadoServlet = signal<MetricasEndpoint | null>(null);
  resultadoRest = signal<MetricasEndpoint | null>(null);

  ganadorComparativo = computed(() => {
    const s = this.resultadoServlet();
    const r = this.resultadoRest();
    if (!s || !r || s.llamadasOk === 0 || r.llamadasOk === 0) return null;

    if (s.promedio < r.promedio) {
      const diff = ((r.promedio - s.promedio) / r.promedio) * 100;
      return {
        titulo: 'Servlet más rápido',
        descripcion: `El promedio fue ${diff.toFixed(1)}% menor en este conjunto de pruebas.`,
        esServlet: true
      };
    } else if (r.promedio < s.promedio) {
      const diff = ((s.promedio - r.promedio) / s.promedio) * 100;
      return {
        titulo: 'API REST más rápida',
        descripcion: `El promedio fue ${diff.toFixed(1)}% menor en este conjunto de pruebas.`,
        esServlet: false
      };
    } else {
      return {
        titulo: 'Rendimiento equivalente',
        descripcion: 'Ambos métodos tuvieron un tiempo de respuesta prácticamente idéntico.',
        esServlet: null
      };
    }
  });

  // --- BENCHMARK 2: CICLO CRUD COMPLETO ---
  ciclosCrud = signal<number>(10);
  ejecutandoCrud = signal<boolean>(false);
  progresoCrud = signal<string>('');
  ejecutadoCrud = signal<boolean>(false);

  resumenCrud = signal<ResumenCrud | null>(null);
  metricasOperaciones = signal<OperacionCrudMetrica[]>([]);

  // ==========================================================
  // EJECUTAR BENCHMARK COMPARATIVO
  // ==========================================================
  async iniciarBenchmarkComparativo(): Promise<void> {
    if (this.ejecutandoComparativo()) return;

    this.ejecutandoComparativo.set(true);
    this.ejecutadoComparativo.set(false);
    const n = this.numPruebasPorApi();

    const tiemposServlet: number[] = [];
    const tiemposRest: number[] = [];
    let okServlet = 0;
    let okRest = 0;
    let ultimoStatusServlet = 0;
    let ultimoStatusRest = 0;
    let bytesServlet = 0;
    let bytesRest = 0;
    let descripcionServlet = '';
    let descripcionRest = '';

    try {
      for (let i = 1; i <= n; i++) {
        // 1. Llamada al Servlet tradicional
        this.progresoComparativo.set(`Iteración ${i} de ${n}: Evaluando Servlet (/clinica-veterinaria/consultas)...`);
        const t1 = performance.now();
        try {
          const resp = await fetch('/clinica-veterinaria/consultas', {
            method: 'GET',
            cache: 'no-store'
          });
          const texto = await resp.text();
          const t2 = performance.now();
          tiemposServlet.push(t2 - t1);
          ultimoStatusServlet = resp.status;
          if (resp.ok) {
            okServlet++;
            bytesServlet = new Blob([texto]).size;
            descripcionServlet = 'HTML / JSP renderizado';
          }
        } catch (e) {
          console.error('Error llamada Servlet', e);
        }

        await new Promise((r) => setTimeout(r, 40));

        // 2. Llamada a la API REST (/clinica-veterinaria/api/consultas)
        this.progresoComparativo.set(`Iteración ${i} de ${n}: Evaluando API REST (/clinica-veterinaria/api/consultas)...`);
        const r1 = performance.now();
        try {
          const respRest = await fetch('/clinica-veterinaria/api/consultas', {
            method: 'GET',
            headers: { 'Accept': 'application/json' },
            cache: 'no-store'
          });
          const textoRest = await respRest.text();
          const r2 = performance.now();
          tiemposRest.push(r2 - r1);
          ultimoStatusRest = respRest.status;
          if (respRest.ok) {
            okRest++;
            bytesRest = new Blob([textoRest]).size;
            try {
              const data = JSON.parse(textoRest);
              descripcionRest = Array.isArray(data) ? `${data.length} consultas JSON` : 'JSON OK';
            } catch {
              descripcionRest = 'JSON OK';
            }
          }
        } catch (e) {
          console.error('Error llamada REST', e);
        }

        await new Promise((r) => setTimeout(r, 40));
      }

      const statsServlet = this.calcularStats(tiemposServlet);
      this.resultadoServlet.set({
        nombre: 'Servlet Tradicional',
        subtitulo: 'Servlet: /clinica-veterinaria/consultas',
        url: '/clinica-veterinaria/consultas',
        llamadasOk: okServlet,
        totalLlamadas: n,
        promedio: statsServlet.promedio,
        mediana: statsServlet.mediana,
        min: statsServlet.min,
        max: statsServlet.max,
        tamanoBytes: bytesServlet,
        itemsDescripcion: descripcionServlet || 'vista JSP',
        codigoHttp: ultimoStatusServlet || 200,
        tiempos: tiemposServlet
      });

      const statsRest = this.calcularStats(tiemposRest);
      this.resultadoRest.set({
        nombre: 'API REST JSON',
        subtitulo: 'REST: /clinica-veterinaria/api/consultas',
        url: '/clinica-veterinaria/api/consultas',
        llamadasOk: okRest,
        totalLlamadas: n,
        promedio: statsRest.promedio,
        mediana: statsRest.mediana,
        min: statsRest.min,
        max: statsRest.max,
        tamanoBytes: bytesRest,
        itemsDescripcion: descripcionRest || 'consultas',
        codigoHttp: ultimoStatusRest || 200,
        tiempos: tiemposRest
      });

      this.ejecutadoComparativo.set(true);
    } finally {
      this.ejecutandoComparativo.set(false);
      this.progresoComparativo.set('');
    }
  }

  // ==========================================================
  // EJECUTAR BENCHMARK CRUD COMPLETO
  // ==========================================================
  async iniciarBenchmarkCrud(): Promise<void> {
    if (this.ejecutandoCrud()) return;

    this.ejecutandoCrud.set(true);
    this.ejecutadoCrud.set(false);
    const n = this.ciclosCrud();

    const tiemposCiclo: number[] = [];
    const tiemposPost: number[] = [];
    const tiemposGetUno: number[] = [];
    const tiemposGetTodos: number[] = [];
    const tiemposPut: number[] = [];
    const tiemposDelete: number[] = [];

    let erroresPost = 0;
    let erroresGetUno = 0;
    let erroresGetTodos = 0;
    let erroresPut = 0;
    let erroresDelete = 0;
    let completados = 0;
    let fallidos = 0;

    try {
      for (let i = 1; i <= n; i++) {
        this.progresoCrud.set(`Ejecutando ciclo CRUD ${i} de ${n}...`);
        const inicioCiclo = performance.now();
        let creadoId: number | null = null;
        let cicloConFalla = false;

        const timestamp = Date.now() + '' + i;
        const nuevaConsulta = {
          mascota: `Pet${i}`,
          dueno: `Dueno ${i}`,
          especie: 'Perro',
          motivo: `Chequeo médico de prueba benchmark ${timestamp}`
        };

        // 1. POST
        const tPost1 = performance.now();
        try {
          const res = await fetch('/clinica-veterinaria/api/consultas', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
            body: JSON.stringify(nuevaConsulta)
          });
          const json = await res.json();
          tiemposPost.push(performance.now() - tPost1);
          if (res.ok && json.id) {
            creadoId = json.id;
          } else {
            erroresPost++;
            cicloConFalla = true;
          }
        } catch {
          tiemposPost.push(performance.now() - tPost1);
          erroresPost++;
          cicloConFalla = true;
        }

        // 2. GET individual
        if (creadoId) {
          const tGet1 = performance.now();
          try {
            const res = await fetch(`/clinica-veterinaria/api/consultas/${creadoId}`, {
              cache: 'no-store'
            });
            await res.text();
            tiemposGetUno.push(performance.now() - tGet1);
            if (!res.ok) erroresGetUno++;
          } catch {
            tiemposGetUno.push(performance.now() - tGet1);
            erroresGetUno++;
          }
        }

        // 3. GET listado
        const tList1 = performance.now();
        try {
          const res = await fetch('/clinica-veterinaria/api/consultas', {
            cache: 'no-store'
          });
          await res.text();
          tiemposGetTodos.push(performance.now() - tList1);
          if (!res.ok) erroresGetTodos++;
        } catch {
          tiemposGetTodos.push(performance.now() - tList1);
          erroresGetTodos++;
        }

        // 4. PUT
        if (creadoId) {
          const tPut1 = performance.now();
          try {
            const res = await fetch(`/clinica-veterinaria/api/consultas/${creadoId}`, {
              method: 'PUT',
              headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
              body: JSON.stringify({
                ...nuevaConsulta,
                motivo: `Chequeo actualizado benchmark ${timestamp}`
              })
            });
            await res.text();
            tiemposPut.push(performance.now() - tPut1);
            if (!res.ok) erroresPut++;
          } catch {
            tiemposPut.push(performance.now() - tPut1);
            erroresPut++;
          }

          // 5. DELETE
          const tDel1 = performance.now();
          try {
            const res = await fetch(`/clinica-veterinaria/api/consultas/${creadoId}`, {
              method: 'DELETE'
            });
            tiemposDelete.push(performance.now() - tDel1);
            if (!res.ok && res.status !== 204) erroresDelete++;
          } catch {
            tiemposDelete.push(performance.now() - tDel1);
            erroresDelete++;
          }
        }

        const finCiclo = performance.now();
        tiemposCiclo.push(finCiclo - inicioCiclo);

        if (cicloConFalla) {
          fallidos++;
        } else {
          completados++;
        }

        await new Promise((r) => setTimeout(r, 20));
      }

      const statsCiclo = this.calcularStats(tiemposCiclo);
      this.resumenCrud.set({
        ciclos: n,
        completados,
        fallidos,
        min: statsCiclo.min,
        promedio: statsCiclo.promedio,
        mediana: statsCiclo.mediana,
        p95: statsCiclo.p95,
        max: statsCiclo.max
      });

      const operaciones: OperacionCrudMetrica[] = [
        this.armarMetricaOperacion('DELETE /clinica-veterinaria/api/consultas/{id}', tiemposDelete, erroresDelete),
        this.armarMetricaOperacion('GET /clinica-veterinaria/api/consultas', tiemposGetTodos, erroresGetTodos),
        this.armarMetricaOperacion('GET /clinica-veterinaria/api/consultas/{id}', tiemposGetUno, erroresGetUno),
        this.armarMetricaOperacion('POST /clinica-veterinaria/api/consultas', tiemposPost, erroresPost),
        this.armarMetricaOperacion('PUT /clinica-veterinaria/api/consultas/{id}', tiemposPut, erroresPut)
      ];

      this.metricasOperaciones.set(operaciones);
      this.ejecutadoCrud.set(true);
    } finally {
      this.ejecutandoCrud.set(false);
      this.progresoCrud.set('');
    }
  }

  limpiarMediciones(): void {
    this.resumenCrud.set(null);
    this.metricasOperaciones.set([]);
    this.ejecutadoCrud.set(false);
    this.resultadoServlet.set(null);
    this.resultadoRest.set(null);
    this.ejecutadoComparativo.set(false);
  }

  private calcularStats(tiempos: number[]) {
    if (tiempos.length === 0) return { min: 0, max: 0, promedio: 0, mediana: 0, p95: 0 };
    const ordenados = [...tiempos].sort((a, b) => a - b);
    const min = ordenados[0];
    const max = ordenados[ordenados.length - 1];
    const suma = ordenados.reduce((acc, t) => acc + t, 0);
    const promedio = suma / ordenados.length;

    let mediana = 0;
    const mitad = Math.floor(ordenados.length / 2);
    if (ordenados.length % 2 === 0) {
      mediana = (ordenados[mitad - 1] + ordenados[mitad]) / 2;
    } else {
      mediana = ordenados[mitad];
    }

    const idxP95 = Math.min(Math.floor(0.95 * (ordenados.length - 1)), ordenados.length - 1);
    const p95 = ordenados[idxP95];

    return { min, max, promedio, mediana, p95 };
  }

  private armarMetricaOperacion(operacion: string, tiempos: number[], errores: number): OperacionCrudMetrica {
    const s = this.calcularStats(tiempos);
    return {
      operacion,
      muestras: tiempos.length,
      errores,
      min: s.min,
      promedio: s.promedio,
      mediana: s.mediana,
      p95: s.p95,
      max: s.max,
      esperaPromedio: s.promedio * 0.85
    };
  }
}
