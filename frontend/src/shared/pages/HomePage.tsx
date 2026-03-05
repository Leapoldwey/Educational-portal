import { Link, useNavigate } from 'react-router-dom'
import { useState } from 'react'

export function HomePage() {
  const navigate = useNavigate()
  const [query, setQuery] = useState('')
  const subjects = ['Математика', 'Русский язык', 'Английский', 'Физика', 'Информатика', 'Химия']

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    if (!query) return
    navigate(`/tutors?q=${encodeURIComponent(query)}&page=0`)
  }

  return (
    <div className="relative">
      <div className="relative z-10 max-w-5xl mx-auto text-center py-10 md:py-16 px-6 md:px-8">
      <div className="inline-flex items-center px-3 py-1 rounded-full text-sm bg-white/85 text-blue-700 mb-4">
        Образовательный портал
      </div>
      <h1 className="text-3xl md:text-4xl font-bold text-gray-900 mb-4">
        Найдите репетитора для себя или ребёнка
      </h1>
      <p className="text-gray-700 mb-8 text-base md:text-lg">
        Выберите предмет, формат занятий и начните учиться с проверенными преподавателями.
      </p>
      <form onSubmit={handleSearch} className="max-w-xl mx-auto flex flex-col sm:flex-row gap-2 mb-6">
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Поиск репетитора по предмету"
          className="flex-1 border border-gray-300 rounded-lg px-4 py-3 focus:outline-none focus:ring-2 focus:ring-blue-500"
        />
        <button
          type="submit"
          className="px-6 py-3 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
        >
          Найти
        </button>
      </form>
      <div className="flex flex-wrap justify-center gap-2 mb-6">
        {subjects.map((s) => (
          <button
            key={s}
            onClick={() => navigate(`/tutors?q=${encodeURIComponent(s)}&page=0`)}
            className="px-4 py-2 rounded-full bg-white/85 text-blue-700 hover:bg-white text-sm"
          >
            {s}
          </button>
        ))}
      </div>
      <Link
        to="/tutors"
        className="inline-block bg-blue-600 text-white px-6 py-3 rounded-lg hover:bg-blue-700 font-medium"
      >
        Смотреть каталог репетиторов
      </Link>
      </div>
    </div>
  )
}
