
import React, { useState } from 'react';
import GoldCalculator from './components/GoldCalculator';
import { ShieldCheck, X, Phone } from 'lucide-react';
import profileImage from './assets/profile.jpg';

const App: React.FC = () => {
  const [isAboutOpen, setIsAboutOpen] = useState(false);

  const authorInfo = {
    name: "Muthu Kumar",
    phone: "9786687381",
    photo: profileImage
  };

  const handleTitleDoubleClick = () => {
    setIsAboutOpen(true);
  };

  return (
    <div className="h-full flex flex-col bg-slate-950 text-slate-100 font-inter overflow-hidden relative">
      {/* Fixed Header */}
      <header className="p-4 border-b border-slate-900 bg-slate-900/50 flex items-center justify-between shrink-0 z-20">
        <div
          className="flex items-center gap-3 select-none cursor-pointer"
          onDoubleClick={handleTitleDoubleClick}
          title="Double click for info"
        >
          <div className="p-2 bg-gradient-to-br from-amber-300 to-amber-600 rounded-lg shadow-lg">
            <ShieldCheck className="w-5 h-5 text-slate-950" />
          </div>
          <h1 className="text-lg font-black tracking-tight leading-none">
            <span className="bg-gradient-to-r from-white via-amber-200 to-amber-500 bg-clip-text text-transparent bg-[length:200%_auto] animate-text-pan">
              Goldsmith Pro<br /><span className="text-[10px] uppercase tracking-[0.2em] text-amber-500/80">Alloy Precision</span>
            </span>
          </h1>
        </div>

        <div className="flex items-center gap-2 px-3 py-1.5 bg-slate-950 border border-slate-800 rounded-full shadow-[inset_0_1px_1px_rgba(255,255,255,0.05)]">
          <div className="relative flex items-center justify-center">
            <div className="w-2 h-2 rounded-full bg-emerald-500 animate-status-breath shadow-[0_0_8px_rgba(16,185,129,0.5)]" />
            <div className="absolute w-2 h-2 rounded-full bg-emerald-400 opacity-0 animate-status-ping" />
          </div>
          <span className="text-[10px] font-black text-slate-400 uppercase tracking-widest">System Ready</span>
        </div>
      </header>

      {/* Main Content Area - Just the Calculator */}
      <main className="flex-1 overflow-hidden relative flex items-center justify-center p-2 md:p-8">
        <div className="w-full max-w-md h-full max-h-[700px]">
          <GoldCalculator />
        </div>
      </main>

      {/* About Dialog Overlay */}
      {isAboutOpen && (
        <div
          className="fixed inset-0 z-[100] flex items-center justify-center p-4 bg-slate-950/90 backdrop-blur-xl animate-in fade-in duration-300"
          onClick={() => setIsAboutOpen(false)}
        >
          <div
            className="w-full max-w-sm bg-slate-900 border border-amber-500/30 rounded-[2.5rem] p-8 shadow-[0_0_80px_rgba(245,158,11,0.2)] relative animate-in zoom-in-95 duration-300 overflow-hidden"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Background Decorative Element */}
            <div className="absolute -top-32 -left-32 w-64 h-64 bg-amber-500/10 rounded-full blur-[80px] pointer-events-none" />

            <button
              onClick={() => setIsAboutOpen(false)}
              className="absolute top-6 right-6 p-2 bg-slate-800/80 rounded-full hover:bg-slate-700 transition-colors text-slate-400 hover:text-white z-10"
            >
              <X className="w-5 h-5" />
            </button>

            <div className="flex flex-col items-center text-center">
              {/* Photo Display */}
              <div className="relative mb-8">
                <div className="absolute -inset-2 bg-gradient-to-tr from-amber-600 via-amber-400 to-amber-200 rounded-full blur opacity-50 animate-pulse" />
                <div className="relative w-36 h-36 rounded-full border-4 border-amber-500/30 overflow-hidden bg-slate-800 shadow-2xl">
                  <img
                    src={authorInfo.photo}
                    alt={authorInfo.name}
                    className="w-full h-full object-cover"
                    onError={(e) => {
                      e.currentTarget.src = "https://api.dicebear.com/7.x/avataaars/svg?seed=MuthuKumar";
                    }}
                  />
                </div>
              </div>

              <h2 className="text-3xl font-black tracking-tight mb-2">
                <span className="bg-gradient-to-r from-white via-amber-200 to-amber-500 bg-clip-text text-transparent">
                  {authorInfo.name}
                </span>
              </h2>
              <p className="text-amber-500 text-xs font-black uppercase tracking-[0.25em] mb-6">
                Expert Software Consultant
              </p>

              <div className="w-full space-y-3">
                <a
                  href={`tel:${authorInfo.phone}`}
                  className="flex items-center justify-center gap-3 w-full py-4 bg-slate-800 hover:bg-slate-750 border border-slate-700 rounded-2xl transition-all group/btn"
                >
                  <Phone className="w-5 h-5 text-amber-500 group-hover/btn:scale-110 transition-transform" />
                  <span className="font-bold text-slate-200 text-lg">{authorInfo.phone}</span>
                </a>

                <div className="pt-6 border-t border-slate-800 mt-4 text-[12px] text-slate-500 font-semibold leading-relaxed px-4">
                  Precision Craftsmanship in Digital Gold Metallurgy Systems.
                </div>

                <button
                  onClick={() => setIsAboutOpen(false)}
                  className="mt-6 w-full py-4 bg-gradient-to-b from-slate-800 to-slate-900 border border-slate-700 rounded-2xl font-black text-slate-400 hover:text-white hover:border-amber-500/50 hover:bg-slate-800 transition-all uppercase tracking-widest text-[11px]"
                >
                  Close Profile
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Subtle Footer */}
      <footer className="p-4 text-center border-t border-slate-900 bg-slate-900/20 shrink-0">
        <p className="text-[9px] text-slate-600 font-black uppercase tracking-[0.3em]">
          Professional Metallurgy Standard • v1.3.1
        </p>
      </footer>

      <style dangerouslySetInnerHTML={{
        __html: `
        @keyframes status-breath {
          0%, 100% { transform: scale(1); opacity: 0.8; box-shadow: 0 0 5px rgba(16, 185, 129, 0.4); }
          50% { transform: scale(1.15); opacity: 1; box-shadow: 0 0 12px rgba(16, 185, 129, 0.8); }
        }
        @keyframes status-ping {
          0% { transform: scale(1); opacity: 0.8; }
          100% { transform: scale(2.5); opacity: 0; }
        }
        @keyframes text-pan {
          0% { background-position: 0% center; }
          50% { background-position: 100% center; }
          100% { background-position: 0% center; }
        }
        .animate-status-breath {
          animation: status-breath 3s cubic-bezier(0.4, 0, 0.6, 1) infinite;
        }
        .animate-status-ping {
          animation: status-ping 3s cubic-bezier(0, 0, 0.2, 1) infinite;
        }
        .animate-text-pan {
          animation: text-pan 4s linear infinite;
        }
      `}} />
    </div>
  );
};

export default App;
