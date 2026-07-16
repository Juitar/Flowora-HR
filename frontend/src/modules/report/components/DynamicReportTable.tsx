import { Table } from 'antd'
import type { ReportTableData } from '../types/report'
import { useAmountPrivacy } from './AmountPrivacy'

export function DynamicReportTable({ value, page, onPageChange }: { value: ReportTableData; page: number; onPageChange: (page: number) => void }) {
  const { revealed } = useAmountPrivacy()
  const dataSource = value.page.records.map((record, index) => ({ key: `${page}-${index}`, record }))
  const columns = value.headers.map((header, index) => ({
    title: header,
    key: `${header}-${index}`,
    render: (_: unknown, row: { record: Array<string | number | null> }) => {
      if (!revealed && value.sensitiveColumns.includes(index)) return <span className="sensitive-amount">¥ ••••••</span>
      return row.record[index] == null || row.record[index] === '' ? '--' : String(row.record[index])
    },
  }))
  return <Table rowKey="key" dataSource={dataSource} columns={columns} pagination={{ current: page, pageSize: value.page.pageSize, total: value.page.total, showSizeChanger: false, onChange: onPageChange }} scroll={{ x: Math.max(900, value.headers.length * 128) }} />
}
