import SegmentedControl from './segmented-control';

export interface TabItem<T extends string> {
  id: T;
  label: string;
}

interface TabsProps<T extends string> {
  tabs: TabItem<T>[];
  value: T;
  onChange: (id: T) => void;
  ariaLabel: string;
  idPrefix: string;
  className?: string;
}

function Tabs<T extends string>({ tabs, value, onChange, ariaLabel, idPrefix, className }: TabsProps<T>) {
  return (
    <SegmentedControl
      semantics="tablist"
      ariaLabel={ariaLabel}
      value={value}
      onChange={onChange}
      className={className}
      options={tabs.map((tab) => ({ value: tab.id, label: tab.label, id: `${idPrefix}-tab-${tab.id}`, controls: tab.id === value ? `${idPrefix}-panel-${tab.id}` : undefined }))}
    />
  );
}

export default Tabs;
