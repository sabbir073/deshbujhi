"use client";

import { useEffect } from "react";

const QUESTION = "You have changes that are not saved. Leave without saving them?";

/** The forms on screen that hold unsaved changes. */
const unsaved = new Set<symbol>();

/** Marks a form as unsaved. Call what it gives back once the form is saved or gone. */
export function holdUnsaved(): () => void {
  const form = Symbol("form");
  unsaved.add(form);
  return () => {
    unsaved.delete(form);
  };
}

const askMember = (question: string) => window.confirm(question);

/** True when nothing would be lost, or when the member says it may be. */
export function mayLeave(ask: (question: string) => boolean = askMember): boolean {
  return unsaved.size === 0 || ask(QUESTION);
}

/** The same question for one form alone, such as a window that is being closed. */
export function mayDiscard(changed: boolean, ask: (question: string) => boolean = askMember): boolean {
  return !changed || ask(QUESTION);
}

/** True for a plain click on a link that takes this tab to another page. */
function leavesThePage(event: MouseEvent): boolean {
  if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return false;
  const link = event.target instanceof Element ? event.target.closest("a[href]") : null;
  return link instanceof HTMLAnchorElement && link.target !== "_blank" && !link.hasAttribute("download");
}

/** Asks before a form with unsaved changes is left by a link, a reload or by closing the tab. */
export function useLeaveGuard(changed: boolean) {
  useEffect(() => {
    if (!changed) return;
    const release = holdUnsaved();
    const onClick = (event: MouseEvent) => {
      if (leavesThePage(event) && !mayLeave()) {
        event.preventDefault();
        event.stopImmediatePropagation();
      }
    };
    const onUnload = (event: BeforeUnloadEvent) => event.preventDefault();
    document.addEventListener("click", onClick, true);
    window.addEventListener("beforeunload", onUnload);
    return () => {
      release();
      document.removeEventListener("click", onClick, true);
      window.removeEventListener("beforeunload", onUnload);
    };
  }, [changed]);
}
