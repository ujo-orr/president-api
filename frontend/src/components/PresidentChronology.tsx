import { useLayoutEffect, useRef } from 'react'
import type { KeyboardEvent, RefObject } from 'react'
import { NavLink, useOutletContext } from 'react-router-dom'
import { formatPresidentialNumbers, formatRepublics } from '../data/presidents'
import type { President } from '../types/archive'
import { PresidentPortrait } from './PresidentPortrait'

export function PresidentChronology({ presidents }: { presidents: President[] }) {
  const section = useRef<HTMLElement>(null)
  const scrollRegion = useRef<HTMLDivElement>(null)
  const progressBar = useRef<HTMLProgressElement>(null)
  const scrollPosition = useOutletContext<RefObject<number>>()

  useLayoutEffect(() => {
    const chronology = section.current
    const rail = scrollRegion.current
    const progress = progressBar.current
    if (!chronology || !rail || !progress) return

    // 화면 폭 변화에 대응하는 가로 위치 비율 복원
    rail.scrollLeft = scrollPosition.current * (rail.scrollWidth - rail.clientWidth)

    // 이동 가능한 구간에서만 세로 휠을 가로 이동으로 전환
    const moveTrack = (event: WheelEvent) => {
      if (!event.cancelable || event.ctrlKey || event.shiftKey) return
      const mode = event.deltaMode
      if (Math.abs(event.deltaY) <= Math.abs(event.deltaX)) return

      const distance = mode === 1 ? 16 : mode === 2 ? rail.clientWidth : 1
      const maxOffset = rail.scrollWidth - rail.clientWidth
      const next = Math.min(maxOffset, Math.max(0, rail.scrollLeft + event.deltaY * distance))
      if (Math.abs(next - rail.scrollLeft) < 1) return

      event.preventDefault()
      rail.scrollLeft = next
    }

    const updateProgress = () => {
      const maxOffset = rail.scrollWidth - rail.clientWidth
      progress.value = maxOffset > 0 ? Math.round(100 * rail.scrollLeft / maxOffset) : 100
    }

    chronology.addEventListener('wheel', moveTrack, { passive: false })
    rail.addEventListener('scroll', updateProgress, { passive: true })
    const observer = new ResizeObserver(updateProgress)
    observer.observe(rail)
    if (rail.firstElementChild) observer.observe(rail.firstElementChild)
    updateProgress()

    return () => {
      const maxOffset = rail.scrollWidth - rail.clientWidth
      if (maxOffset > 0) scrollPosition.current = rail.scrollLeft / maxOffset
      chronology.removeEventListener('wheel', moveTrack)
      rail.removeEventListener('scroll', updateProgress)
      observer.disconnect()
    }
  }, [scrollPosition])

  function revealCard(card: HTMLAnchorElement) {
    const rail = scrollRegion.current
    if (!rail) return

    const { left, right } = card.getBoundingClientRect()
    const railLeft = rail.getBoundingClientRect().left + rail.clientLeft
    const railRight = railLeft + rail.clientWidth
    if (left < railLeft) rail.scrollLeft += left - railLeft
    else if (right > railRight) rail.scrollLeft += right - railRight
  }

  // 카드 링크의 키보드 초점 이동
  function navigateTrack(event: KeyboardEvent<HTMLElement>) {
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return
    if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return

    const cards = Array.from(event.currentTarget.querySelectorAll<HTMLAnchorElement>('.president-card'))
    const current = cards.findIndex((card) => card === event.target)
    if (current === -1 && event.target !== event.currentTarget) return

    const last = cards.length - 1
    const step = event.key === 'ArrowRight' ? 1 : -1
    const next = event.key === 'Home' ? 0 : event.key === 'End' ? last : Math.min(last, Math.max(0, current + step))
    const card = cards[next]
    if (!card) return
    event.preventDefault()
    if (card === document.activeElement) revealCard(card)
    else card.focus({ preventScroll: true })
  }

  return (
    <section className="chronology container" id="chronology" aria-label="대통령 연대기" tabIndex={-1} ref={section}
      onKeyDown={navigateTrack}>
      <h1 className="visually-hidden">대통령 연대기</h1>
      <div className="chronology-navigation">
        <div className="chronology-scroll" role="region" aria-label="취임 순서대로 나열한 대통령 카드"
          aria-keyshortcuts="ArrowLeft ArrowRight Home End" ref={scrollRegion}>
          <div className="chronology-track">
            <ol className="president-cards">
              {presidents.map((person, index) => (
                <li key={person.id}>
                  <NavLink className="president-card" to={`/presidents/${person.id}`} viewTransition={typeof document.startViewTransition === 'function'}
                    id={`chronology-card-${person.id}`} aria-label={`${person.name} 대통령 기록 보기`}
                    onFocus={(event) => revealCard(event.currentTarget)}>
                    <PresidentPortrait person={person} loading={index < 3 ? 'eager' : 'lazy'} />
                    <div className="card-text">
                      <h2>{person.name}</h2>
                      <p>{formatPresidentialNumbers(person.presidentialNumbers)}</p>
                      <p>{formatRepublics(person.republics)}</p>
                    </div>
                  </NavLink>
                </li>
              ))}
            </ol>
            <ol className="chronology-years" aria-label="카드 순서에 따른 취임 연도">
              {presidents.map((person) => (
                <li key={person.id}>{person.terms[0].startDate.slice(0, 4)}</li>
              ))}
            </ol>
          </div>
        </div>
        <progress className="chronology-progress" max={100} value={0} aria-label="연대기 탐색 진행도" ref={progressBar} />
      </div>
    </section>
  )
}
