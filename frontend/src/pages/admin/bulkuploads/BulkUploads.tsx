import { useEffect, useState, type FormEvent } from 'react'
import { getAdminProductImportJobs, importAdminProducts } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { ProductImportJob } from '../../../types/admin'
import { AdminLayout } from '../AdminLayout'

export const BulkUploads = () => {
  const { token } = useAuth()
  const [importJobs, setImportJobs] = useState<ProductImportJob[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [importingProducts, setImportingProducts] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        setImportJobs(await getAdminProductImportJobs(token))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load import jobs.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const handleImportProducts = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!importFile) {
      setError('Choose a CSV file to import.')
      return
    }

    setImportingProducts(true)
    setError(null)
    setSuccessMessage(null)
    try {
      const job = await importAdminProducts(token, importFile)
      setImportJobs((current) => [job, ...current])
      setImportFile(null)
      setSuccessMessage(`Product import finished with status ${job.status}.`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not import the product file.')
    } finally {
      setImportingProducts(false)
    }
  }

  return (
    <AdminLayout
      title="Bulk Uploads"
      description="Import products from CSV or JSON files. Required columns: categoryId, name, slug, sku, price. Optional: brand, description, rating, stockQuantity, active, weightKg, weightLb, lengthCm, widthCm, heightCm, lengthIn, widthIn, heightIn (dimensions may be left empty). Product images are added afterwards in Product Images."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-grid">
        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Upload file</h2>
            </div>
          </div>

          <form className="admin-form" onSubmit={handleImportProducts}>
            <label>
              Product CSV or JSON file
              <input
                type="file"
                accept=".csv,.json,text/csv,application/json"
                onChange={(event) => setImportFile(event.target.files?.[0] ?? null)}
              />
            </label>
            <div className="admin-actions-row">
              <button type="submit" className="admin-primary-btn" disabled={importingProducts || !importFile}>
                {importingProducts ? 'Importing...' : 'Upload and import'}
              </button>
            </div>
          </form>
        </article>

        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Import jobs</h2>
            </div>
          </div>

          <div className="admin-list admin-list-scrollable">
            {loading ? (
              <p>Loading import jobs...</p>
            ) : importJobs.length === 0 ? (
              <div className="admin-empty-state">No import jobs yet.</div>
            ) : (
              importJobs.map((job) => (
                <div key={job.id} className="admin-list-item">
                  <div>
                    <strong>{job.filename}</strong>
                    <p>
                      {job.status} • {job.successfulRows ?? 0} succeeded • {job.failedRows ?? 0} failed
                    </p>
                    {job.errorReport && <pre className="admin-error-report">{job.errorReport}</pre>}
                  </div>
                </div>
              ))
            )}
          </div>
        </article>
      </section>
    </AdminLayout>
  )
}
