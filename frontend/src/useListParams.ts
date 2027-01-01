import { useSearchParams } from 'react-router'

// The filter and the page of a list. They are in the address, so refresh and the Back button keep them.
export function useListParams<Status extends string>() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') as Status | null
  const page = Math.max(1, Math.floor(Number(params.get('page'))) || 1)

  // A new filter always starts at page 1.
  function show(newStatus: Status | null, newPage = 1) {
    setParams({
      ...(newStatus && { status: newStatus }),
      ...(newPage > 1 && { page: String(newPage) }),
    })
  }

  return { status, page, show }
}
