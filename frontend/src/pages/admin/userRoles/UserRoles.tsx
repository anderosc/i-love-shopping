import { useEffect, useState } from 'react'
import { getAdminRoles, getAdminUsers, updateAdminUserRoles } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { AdminUser } from '../../../types/admin'
import { AdminLayout } from '../AdminLayout'

const USERS_PER_PAGE = 10

export const UserRoles = () => {
  const { token } = useAuth()
  const [users, setUsers] = useState<AdminUser[]>([])
  const [availableRoles, setAvailableRoles] = useState<string[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [roleDrafts, setRoleDrafts] = useState<Record<number, string>>({})
  const [savingUserId, setSavingUserId] = useState<number | null>(null)
  const [searchTerm, setSearchTerm] = useState('')
  const [page, setPage] = useState(1)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        const [userData, rolesData] = await Promise.all([getAdminUsers(token), getAdminRoles(token)])
        setUsers(userData)
        setAvailableRoles(rolesData)
        setRoleDrafts(Object.fromEntries(userData.map((user) => [user.id, user.roles[0] ?? ''])))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load users.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const setRoleDraft = (userId: number, role: string) => {
    setRoleDrafts((current) => ({ ...current, [userId]: role }))
  }

  const handleRoleSave = async (userId: number) => {
    setSavingUserId(userId)
    setError(null)
    setSuccessMessage(null)
    try {
      const selectedRole = roleDrafts[userId] ?? ''
      const updated = await updateAdminUserRoles(token, userId, [selectedRole])
      setUsers((current) => current.map((user) => (user.id === userId ? updated : user)))
      setRoleDrafts((current) => ({ ...current, [userId]: updated.roles[0] ?? '' }))
      setSuccessMessage('User role updated.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update user roles.')
    } finally {
      setSavingUserId(null)
    }
  }

  const normalizedSearchTerm = searchTerm.trim().toLowerCase()
  const filteredUsers = users.filter((user) => {
    if (!normalizedSearchTerm) {
      return true
    }

    const fullName = `${user.firstName ?? ''} ${user.lastName ?? ''}`.trim().toLowerCase()
    return user.email.toLowerCase().includes(normalizedSearchTerm) || fullName.includes(normalizedSearchTerm)
  })
  const totalPages = Math.max(1, Math.ceil(filteredUsers.length / USERS_PER_PAGE))
  const currentPage = Math.min(page, totalPages)
  const visibleUsers = filteredUsers.slice((currentPage - 1) * USERS_PER_PAGE, currentPage * USERS_PER_PAGE)

  return (
    <AdminLayout
      title="User Roles"
      description="View users and assign a single role. Admins must enable 2FA before they can use the admin console."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-card admin-users-card">
        {loading ? (
          <p>Loading users...</p>
        ) : (
          <>
            <div className="admin-card-header admin-users-toolbar">
              <div>
                <h2>Users</h2>
                <p>{filteredUsers.length} matching users</p>
              </div>
              <label className="admin-users-search" htmlFor="user-role-search">
                Search users
                <input
                  id="user-role-search"
                  value={searchTerm}
                  onChange={(event) => {
                    setSearchTerm(event.target.value)
                    setPage(1)
                  }}
                  placeholder="Search by name or email"
                />
              </label>
            </div>
            {visibleUsers.length === 0 ? (
              <div className="admin-empty-state">No users match that search.</div>
            ) : (
              <div className="admin-user-grid">
                {visibleUsers.map((user) => (
              <article key={user.id} className="admin-user-card">
                <div className="admin-user-head">
                  <div>
                    <strong>{user.firstName || user.lastName ? `${user.firstName ?? ''} ${user.lastName ?? ''}`.trim() : user.email}</strong>
                    <p>{user.email}</p>
                    <p>ID: {user.id}</p>
                  </div>
                  <span className={`admin-status-chip ${user.enabled ? 'active' : 'inactive'}`}>{user.enabled ? 'Enabled' : 'Disabled'}</span>
                </div>
                <div className="admin-role-list">
                  {availableRoles.map((role) => (
                    <label key={role} className="admin-checkbox">
                      <input
                        type="radio"
                        name={`role-${user.id}`}
                        checked={(roleDrafts[user.id] ?? user.roles[0] ?? '') === role}
                        onChange={() => setRoleDraft(user.id, role)}
                      />
                      {role}
                    </label>
                  ))}
                </div>
                <button
                  type="button"
                  className="admin-primary-btn"
                  disabled={savingUserId === user.id || !(roleDrafts[user.id] ?? user.roles[0] ?? '')}
                  onClick={() => void handleRoleSave(user.id)}
                >
                  {savingUserId === user.id ? 'Saving...' : 'Save role'}
                </button>
              </article>
                ))}
              </div>
            )}
            <div className="admin-inline-actions admin-users-pagination">
              <button
                type="button"
                className="admin-secondary-btn"
                disabled={currentPage === 1}
                onClick={() => setPage((current) => Math.max(1, current - 1))}
              >
                Previous
              </button>
              <span>Page {currentPage} of {totalPages}</span>
              <button
                type="button"
                className="admin-secondary-btn"
                disabled={currentPage === totalPages}
                onClick={() => setPage((current) => Math.min(totalPages, current + 1))}
              >
                Next
              </button>
            </div>
          </>
        )}
      </section>
    </AdminLayout>
  )
}
