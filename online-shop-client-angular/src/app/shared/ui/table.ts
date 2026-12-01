import { Directive } from '@angular/core';

@Directive({
  selector: 'table[appTable]',
  host: { class: 'w-full text-sm' },
})
export class TableDirective {}

@Directive({
  selector: 'thead[appTableHeader]',
  host: { class: 'border-b border-border text-left' },
})
export class TableHeaderDirective {}

@Directive({
  selector: 'tr[appTableRow]',
  host: { class: 'border-b border-border last:border-0' },
})
export class TableRowDirective {}

@Directive({
  selector: 'th[appTableHead]',
  host: { class: 'px-3 py-2 font-medium text-muted-foreground' },
})
export class TableHeadDirective {}

@Directive({
  selector: 'td[appTableCell]',
  host: { class: 'px-3 py-2' },
})
export class TableCellDirective {}
