(() => {
    const context = globalThis.SillyTavern?.getContext?.();
    if (!context?.chat) return null;

    const stream = context.streamingProcessor;
    const streamingId = stream && !stream.isFinished ? stream.messageId : -1;
    const messages = document.querySelectorAll('#chat .mes[mesid]');
    for (let index = messages.length - 1; index >= 0; index--) {
        const element = messages[index];
        const id = Number(element.getAttribute('mesid'));
        const message = context.chat[id];
        if (!message || message.is_user || message.is_system || id === streamingId) continue;

        const text = element.querySelector('.mes_text')?.innerText.trim();
        if (text) return text;
    }
    return null;
})()
