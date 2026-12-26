import { AfterViewInit, Component, ElementRef, input, OnChanges, OnDestroy, ViewChild } from '@angular/core';
import { BarController, BarElement, CategoryScale, Chart, Legend, LinearScale, Tooltip } from 'chart.js';

Chart.register(BarController, BarElement, CategoryScale, LinearScale, Legend, Tooltip);
export interface CountSeries { label: string; values: number[]; }
const colors = ['#2860f5', '#19805b', '#b66a13', '#a84454'];

@Component({ selector: 'rg-count-chart', template: `
  <div class="chart-area"><canvas #canvas role="img" [attr.aria-label]="title()"></canvas></div>
  <details class="chart-data"><summary>Données du graphique</summary>
    <div class="table-wrap"><table><thead><tr><th scope="col">Catégorie</th>
      @for (s of series(); track s.label) { <th scope="col">{{ s.label }}</th> }</tr></thead>
      <tbody>@for (label of labels(); track label; let i = $index) {
        <tr><th scope="row">{{ label }}</th>@for (s of series(); track s.label) { <td>{{ s.values[i] }}</td> }</tr>
      }</tbody></table></div>
  </details>` })
export class CountChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('canvas') private canvas?: ElementRef<HTMLCanvasElement>;
  readonly title = input.required<string>();
  readonly labels = input.required<string[]>();
  readonly series = input.required<CountSeries[]>();
  private chart?: Chart<'bar', number[], string>;
  ngAfterViewInit(): void { this.render(); }
  ngOnChanges(): void { if (this.chart) this.render(); }
  private render(): void {
    if (!this.canvas) return;
    const datasets = this.series().map((s, i) => ({
      label: s.label, data: s.values, backgroundColor: colors[i % colors.length], borderRadius: 4
    }));
    if (this.chart) {
      this.chart.data = { labels: this.labels(), datasets };
      this.chart.update('none');
    } else {
      this.chart = new Chart(this.canvas.nativeElement, {
        type: 'bar', data: { labels: this.labels(), datasets },
        options: { responsive: true, maintainAspectRatio: false, animation: false,
          scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
          plugins: { legend: { display: this.series().length > 1 } } }
      });
    }
  }
  ngOnDestroy(): void { this.chart?.destroy(); }
}
