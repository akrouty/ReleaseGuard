import { describe, expect, it, vi } from 'vitest';
import { firstValueFrom, of } from 'rxjs';
import { WorkflowApi } from '../core/workflow-api.service';
import { recentEvaluations } from './overview.component';

describe('Échantillon du tableau de bord', () => {
  it.each([0, 20, 100, 101, 150, 250])('retient au plus les 100 derniers sur %i', async total => {
    const fetch = vi.fn((page: number) => of({
      totalElements: total,
      content: Array.from({ length: Math.max(0, Math.min(100, total - page * 100)) }, (_, i) => page * 100 + i + 1)
    }));
    const result = await firstValueFrom(recentEvaluations({ evaluations: fetch } as unknown as WorkflowApi));
    expect(result.total).toBe(total);
    expect(result.items).toEqual(Array.from({ length: Math.min(total, 100) }, (_, i) => Math.max(0, total - 100) + i + 1));
  });
});
