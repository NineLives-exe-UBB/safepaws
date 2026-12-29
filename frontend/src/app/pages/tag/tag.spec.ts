import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { Mock } from 'vitest';

import { TagPage } from './tag';

describe('TagPage', () => {
  let fixture: ComponentFixture<TagPage>;
  let element: HTMLElement;
  let navigate: Mock;

  async function render(query: Record<string, string> = {}): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { queryParamMap: convertToParamMap(query) } },
        },
      ],
    });
    navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true) as Mock;
    fixture = TestBed.createComponent(TagPage);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  const breakdown = () => element.querySelector('.breakdown')?.textContent?.trim();
  const previewName = () => element.querySelector('app-tag-preview .name')?.textContent?.trim();
  const buyButton = () => element.querySelector<HTMLButtonElement>('.buy')!;
  const nameInput = () => element.querySelector<HTMLInputElement>('#petName')!;
  const optionTexts = (selector: string) =>
    [...element.querySelectorAll(`${selector} .option`)].map((option) =>
      option.textContent?.replace(/\s+/g, ' ').trim(),
    );

  async function typeName(value: string): Promise<void> {
    nameInput().value = value;
    nameInput().dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function choose(id: string): Promise<void> {
    element.querySelector<HTMLInputElement>(`#${id}`)!.click();
    await fixture.whenStable();
  }

  async function chooseQuantity(value: string): Promise<void> {
    const select = element.querySelector<HTMLSelectElement>('#quantity')!;
    select.value = value;
    select.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  }

  it('should start with a round silver tag and the base price', async () => {
    await render();

    expect(previewName()).toBe('Your pet');
    expect(element.querySelector('app-tag-preview svg')?.classList).toContain('tag-silver');
    expect(breakdown()).toBe('Base 29 lei');
  });

  it('should show the extra price next to every choice that costs more', async () => {
    await render();

    expect(optionTexts('.shapes')).toEqual(['Round', 'Bone +5 lei', 'Heart +5 lei']);
    expect(optionTexts('.colors')).toEqual([
      'Silver',
      'Pink +4 lei',
      'Turquoise +4 lei',
      'Gold +8 lei',
    ]);
  });

  it('should update the preview and the price with every choice', async () => {
    await render();

    await typeName('Mira');
    await choose('shape-HEART');
    await choose('color-GOLD');
    await chooseQuantity('2');

    expect(previewName()).toBe('Mira');
    expect(element.querySelector('app-tag-preview svg')?.classList).toContain('tag-gold');
    expect(element.querySelector('app-tag-preview path.body')).not.toBeNull();
    expect(breakdown()).toBe('Base 29 lei · Heart +5 · Gold +8 = 42 lei × 2 = 84 lei');
  });

  it('should keep the name to 12 characters', async () => {
    await render();

    expect(nameInput().getAttribute('maxlength')).toBe('12');

    await typeName('Mira the Great Cat');
    expect(previewName()).toBe('Mira the Gre');
  });

  it('should not let the user buy without a name', async () => {
    await render();
    expect(buyButton().disabled).toBe(true);
    expect(element.querySelector('.field-hint')).not.toBeNull();

    await typeName('   ');
    expect(buyButton().disabled).toBe(true);

    await typeName('Mira');
    expect(buyButton().disabled).toBe(false);
    expect(element.querySelector('.field-hint')).toBeNull();
  });

  it('should go to the checkout with the choices in the URL', async () => {
    await render();
    await typeName('Mira');
    await choose('shape-HEART');
    await chooseQuantity('3');

    buyButton().click();

    expect(navigate).toHaveBeenCalledWith(['/tag/checkout'], {
      queryParams: { name: 'Mira', shape: 'HEART', color: 'SILVER', quantity: '3' },
    });
  });

  it('should bring back the choices from the URL', async () => {
    await render({ name: 'Rex', shape: 'BONE', color: 'PINK', quantity: '3' });

    expect(nameInput().value).toBe('Rex');
    expect(element.querySelector<HTMLInputElement>('#shape-BONE')!.checked).toBe(true);
    expect(element.querySelector<HTMLInputElement>('#color-PINK')!.checked).toBe(true);
    expect(breakdown()).toBe('Base 29 lei · Bone +5 · Pink +4 = 38 lei × 3 = 114 lei');
  });
});
