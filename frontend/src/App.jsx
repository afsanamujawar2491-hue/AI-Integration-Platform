import { useEffect, useState } from 'react';
import { Bot, Sparkles, Send, RefreshCw, Plus, MessageSquare, Settings2, Zap } from 'lucide-react';
import './style.css';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

const providers = [
  { id: 'openai', name: 'OpenAI' },
  { id: 'nvidia', name: 'NVIDIA Build' },
  { id: 'openrouter', name: 'OpenRouter' }
];

export default function App() {
  const [provider, setProvider] = useState('openrouter');
  const [models, setModels] = useState([]);
  const [model, setModel] = useState('');
  const [loadingModels, setLoadingModels] = useState(false);
  const [question, setQuestion] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [messages, setMessages] = useState(() => {
    try { return JSON.parse(localStorage.getItem('ai_messages') || '[]'); } catch { return []; }
  });

  useEffect(() => { localStorage.setItem('ai_messages', JSON.stringify(messages)); }, [messages]);

  async function refreshModels() {
    setLoadingModels(true); setError('');
    try {
      const response = await fetch(`${API_BASE_URL}/api/ai/models?provider=${provider}`);
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'Could not load models');
      setModels(data.data || []);
      setModel(data.data?.[0]?.id || '');
    } catch (e) { setError(e.message); }
    finally { setLoadingModels(false); }
  }

  useEffect(() => { refreshModels(); }, [provider]);

  async function sendMessage(e) {
    e.preventDefault();
    if (!question.trim() || !model || busy) return;
    const prompt = question.trim();
    const updated = [...messages, { role: 'user', content: prompt }];
    setMessages(updated); setQuestion(''); setBusy(true); setError('');
    try {
      const response = await fetch(`${API_BASE_URL}/api/ai/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ provider, model, messages: updated })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'AI request failed');
      setMessages([...updated, { role: 'assistant', content: data.answer || 'No answer returned.' }]);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  function newChat() { setMessages([]); setError(''); }

  return <div className="app">
    <aside className="sidebar">
      <div className="brand"><span className="brand-icon"><Bot size={22}/></span><span>Model<span className="accent">Hub</span></span></div>
      <button className="new-chat" onClick={newChat}><Plus size={17}/> New chat</button>
      <div className="side-caption">WORKSPACE</div>
      <div className="side-item active"><MessageSquare size={17}/> AI Assistant</div>
      <div className="side-item"><Settings2 size={17}/> Model settings</div>
      <div className="side-note"><Sparkles size={17}/><span>Compare and use models from multiple AI providers in one place.</span></div>
      <div className="sidebar-foot">Simple AI workspace</div>
    </aside>
    <main className="main">
      <header className="topbar"><div><div className="eyebrow">AI WORKSPACE</div><h1>Model Assistant</h1></div><div className="status"><span/> Ready to chat</div></header>
      <section className="controls">
        <label>AI PROVIDER<select value={provider} onChange={e => setProvider(e.target.value)}>{providers.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}</select></label>
        <label className="model-select">MODEL<select value={model} onChange={e => setModel(e.target.value)} disabled={!models.length}><option value="">{loadingModels ? 'Loading models…' : 'Choose a model'}</option>{models.map(m => <option key={m.id} value={m.id}>{m.name || m.id}</option>)}</select></label>
        <button className="refresh" onClick={refreshModels} disabled={loadingModels}><RefreshCw size={16} className={loadingModels ? 'spin' : ''}/> Refresh models</button>
      </section>
      <section className="chat-area">
        {messages.length === 0 ? <div className="welcome">
          <div className="welcome-icon"><Sparkles size={30}/></div>
          <div className="eyebrow">ONE WORKSPACE. MULTIPLE PROVIDERS.</div>
          <h2>What would you like<br/>to explore today?</h2>
          <p>Choose a provider and model above, then start a conversation.</p>
          <div className="suggestions"><button onClick={() => setQuestion('Explain a complex topic in simple terms.')}> <Zap size={15}/> Explain a topic</button><button onClick={() => setQuestion('Help me write a clear project plan.')}> <MessageSquare size={15}/> Create a project plan</button></div>
        </div> : <div className="messages">{messages.map((m,i)=><div className={`message ${m.role}`} key={i}><div className="avatar">{m.role === 'assistant' ? <Bot size={17}/> : 'You'}</div><div className="bubble"><div className="role">{m.role === 'assistant' ? 'MODELHUB' : 'YOU'}</div>{m.content}</div></div>)}{busy && <div className="message assistant"><div className="avatar"><Bot size={17}/></div><div className="bubble">Thinking…</div></div>}</div>}
      </section>
      {error && <div className="error">{error}. Check the selected provider's API key configuration.</div>}
      <form className="composer" onSubmit={sendMessage}><textarea value={question} onChange={e => setQuestion(e.target.value)} placeholder="Message your selected AI model…" rows="2"/><button type="submit" disabled={busy || !question.trim() || !model}><Send size={18}/></button></form>
      <p className="disclaimer">AI responses can be inaccurate. Review important information before relying on it.</p>
    </main>
  </div>;
}
