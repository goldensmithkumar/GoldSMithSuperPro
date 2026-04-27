import React, { useState, useEffect, useRef } from 'react';
import { AlloyState } from '../types';
import { Delete, Layers, Lock, AlertCircle } from 'lucide-react';

type FieldKey = keyof AlloyState;

const INITIAL_STATE: AlloyState = {
  goldCarat: 99.99,
  goldWeight: 10.000,
  alloyCarat: 0.00,
  alloyWeight: 0.909,
  targetCarat: 91.66,
  totalWeight: 10.909
};

const INITIAL_INPUT_STRINGS: Record<string, string> = {
  goldCarat: "99.99",
  goldWeight: "10.000",
  alloyCarat: "0.00",
  alloyWeight: "0.909",
  targetCarat: "91.66",
  totalWeight: "10.909"
};

const GoldCalculator: React.FC = () => {
  const CARAT_PRECISION = 2;
  const WEIGHT_PRECISION = 3;

  const [state, setState] = useState<AlloyState>(INITIAL_STATE);
  const [inputStrings, setInputStrings] = useState<Record<string, string>>(INITIAL_INPUT_STRINGS);

  const [activeField, setActiveField] = useState<FieldKey>('goldWeight');
  const [lockedField, setLockedField] = useState<FieldKey | null>(null);
  const [lastManualWeightField, setLastManualWeightField] = useState<FieldKey>('goldWeight');
  const [lastTap, setLastTap] = useState<{ key: string; time: number }>({ key: '', time: 0 });
  const [error, setError] = useState<string | null>(null);

  const touchStartX = useRef<number | null>(null);

  const isCaratField = (field: FieldKey) => field.toLowerCase().includes('carat');
  const getPrecisionForField = (field: FieldKey) => isCaratField(field) ? CARAT_PRECISION : WEIGHT_PRECISION;

  // Determine if we are in "Enriching" mode
  const isEnriching = state.goldCarat < state.targetCarat;

  useEffect(() => {
    const { goldCarat, alloyCarat, targetCarat } = state;
    if (goldCarat > 100 || alloyCarat > 100 || targetCarat > 100) {
      setError("Carat cannot exceed 100%");
      return;
    }

    const minC = Math.min(goldCarat, alloyCarat);
    const maxC = Math.max(goldCarat, alloyCarat);
    if (targetCarat < minC || targetCarat > maxC) {
      setError(`Target must be between ${minC.toFixed(2)}% and ${maxC.toFixed(2)}%`);
      return;
    }
    setError(null);
  }, [state]);

  const calculateDerivedValues = (field: FieldKey, val: number, current: AlloyState): AlloyState => {
    let s = { ...current, [field]: val };

    if (s.goldCarat >= s.targetCarat) {
      s.alloyCarat = 0.00;
      if (activeField !== 'alloyCarat') {
        setInputStrings(prev => ({ ...prev, alloyCarat: "0.00" }));
      }
    } else {
      if (s.alloyCarat <= s.targetCarat && activeField !== 'alloyCarat') {
        s.alloyCarat = 99.99;
        setInputStrings(prev => ({ ...prev, alloyCarat: "99.99" }));
      }
    }

    const gc = s.goldCarat;
    const ac = s.alloyCarat;
    const tc = s.targetCarat;
    const isPossible = (tc >= Math.min(gc, ac)) && (tc <= Math.max(gc, ac));

    if (!isPossible || Math.abs(tc - ac) < 0.0001) {
      const result = { ...s, alloyWeight: 0, totalWeight: s.goldWeight };
      updateRelatedStrings(result, field);
      return result;
    }

    if (field === 'goldWeight' || (['goldCarat', 'alloyCarat', 'targetCarat'].includes(field) && lastManualWeightField === 'goldWeight')) {
      const aw = (s.goldWeight * (gc - tc)) / (tc - ac);
      const tw = s.goldWeight + aw;
      const result = { ...s, alloyWeight: parseFloat(aw.toFixed(WEIGHT_PRECISION)), totalWeight: parseFloat(tw.toFixed(WEIGHT_PRECISION)) };
      updateRelatedStrings(result, field);
      return result;
    }
    if (field === 'alloyWeight' || (['goldCarat', 'alloyCarat', 'targetCarat'].includes(field) && lastManualWeightField === 'alloyWeight')) {
      const gw = (s.alloyWeight * (tc - ac)) / (gc - tc);
      const tw = gw + s.alloyWeight;
      const result = { ...s, goldWeight: parseFloat(gw.toFixed(WEIGHT_PRECISION)), totalWeight: parseFloat(tw.toFixed(WEIGHT_PRECISION)) };
      updateRelatedStrings(result, field);
      return result;
    }
    if (field === 'totalWeight' || (['goldCarat', 'alloyCarat', 'targetCarat'].includes(field) && lastManualWeightField === 'totalWeight')) {
      const denominator = (gc - ac);
      if (Math.abs(denominator) < 0.0001) return s;
      const gw = (s.totalWeight * (tc - ac)) / denominator;
      const aw = s.totalWeight - gw;
      const result = { ...s, goldWeight: parseFloat(gw.toFixed(WEIGHT_PRECISION)), alloyWeight: parseFloat(aw.toFixed(WEIGHT_PRECISION)) };
      updateRelatedStrings(result, field);
      return result;
    }
    return s;
  };

  const updateRelatedStrings = (newState: AlloyState, sourceField: FieldKey) => {
    const fields: FieldKey[] = ['goldCarat', 'goldWeight', 'alloyCarat', 'alloyWeight', 'targetCarat', 'totalWeight'];
    const updates: Record<string, string> = {};
    fields.forEach(f => {
      if (f !== sourceField) {
        updates[f] = newState[f].toFixed(getPrecisionForField(f));
      }
    });
    setInputStrings(prev => ({ ...prev, ...updates }));
  };

  const handleKeyPress = (key: string) => {
    if (activeField === 'alloyCarat' && !isEnriching) return;

    const now = Date.now();
    const isDoubleTap = lastTap.key === key && now - lastTap.time < 300;
    setLastTap({ key, time: now });

    const currentStr = inputStrings[activeField] || "";
    let nextStr = currentStr;

    if (key === 'backspace') {
      if (isDoubleTap) {
        nextStr = "";
        setLockedField(activeField);
      } else {
        nextStr = currentStr.length <= 1 ? "" : currentStr.slice(0, -1);
        if (nextStr === "") {
          setLockedField(activeField);
        }
      }
    } else if (key === '.') {
      if (currentStr.includes('.')) return;
      nextStr = currentStr === "" ? "0." : currentStr + ".";
    } else {
      if (currentStr.includes('.')) {
        const parts = currentStr.split('.');
        const allowedDecimals = getPrecisionForField(activeField);
        if (parts[1].length >= allowedDecimals) return;
      }

      if (currentStr === "0") nextStr = key;
      else nextStr = currentStr + key;
    }

    if (isCaratField(activeField) && nextStr !== "") {
      const parsedVal = parseFloat(nextStr);
      if (!isNaN(parsedVal) && parsedVal > 100) return;
    }

    setInputStrings(prev => ({ ...prev, [activeField]: nextStr }));
    const parsed = parseFloat(nextStr || "0");

    if (lockedField === activeField && nextStr !== "") {
      setLockedField(null);
    }

    if (!isNaN(parsed)) {
      if (!isCaratField(activeField)) setLastManualWeightField(activeField);
      setState(prev => calculateDerivedValues(activeField, parsed, prev));
    }
  };

  const KeyboardButton = ({ val, label, isAction }: { val: string; label?: React.ReactNode; isAction?: boolean }) => (
    <button
      onClick={() => handleKeyPress(val)}
      className={`
        relative h-full w-full rounded-2xl font-semibold transition-all active:translate-y-0.5 active:shadow-none
        flex items-center justify-center select-none overflow-hidden
        ${isAction
          ? 'bg-gradient-to-b from-slate-600 to-slate-800 text-amber-500 shadow-[0_4px_0_0_#0f172a] text-2xl sm:text-3xl md:text-4xl'
          : 'bg-gradient-to-b from-yellow-100 via-amber-400 to-amber-600 text-slate-950 shadow-[0_4px_0_0_#92400e] text-3xl sm:text-4xl md:text-5xl'}
      `}
    >
      <span className="relative z-10">{label || val}</span>
    </button>
  );

  const DisplayField = ({ label, field, value, suffix, colorClass }: { label: string; field: FieldKey; value: number; suffix: string; colorClass?: string }) => {
    const isAlloyCarat = field === 'alloyCarat';
    const isDisabled = isAlloyCarat && !isEnriching;

    const isActive = activeField === field;
    const isLocked = lockedField === field;
    const isNavigationBlocked = lockedField !== null && lockedField !== field;
    const isDependent = !isCaratField(field) && field !== lastManualWeightField && field !== activeField;
    const isCarat = isCaratField(field);
    const precision = getPrecisionForField(field);
    const displayValue = (isActive || isLocked) ? (inputStrings[field] || "") : value.toFixed(precision);

    const handleClick = () => {
      if (isDisabled || isNavigationBlocked) return;
      setActiveField(field);
      if (!isCaratField(field)) setLastManualWeightField(field);
      if (inputStrings[field] === undefined) setInputStrings(prev => ({ ...prev, [field]: value.toFixed(precision) }));
    };

    const handleTouchEnd = (e: React.TouchEvent) => {
      if (isDisabled || touchStartX.current === null) return;
      const touchEndX = e.changedTouches[0].clientX;
      if (Math.abs(touchEndX - touchStartX.current) > 30) {
        setInputStrings(prev => ({ ...prev, [field]: "" }));
        setState(prev => ({ ...prev, [field]: 0 }));
        if (!isCaratField(field)) setLastManualWeightField(field);
        setLockedField(field);
        setActiveField(field);
      }
      touchStartX.current = null;
    };

    const getFieldStyles = () => {
      if (isDisabled) return 'border-slate-900 bg-slate-950 opacity-40 cursor-not-allowed';
      if (isLocked) return 'border-red-500 bg-red-500/10 animate-glow-alert animate-shake-pause';
      if (isActive) return 'border-amber-500 bg-amber-500/10 animate-glow-soft';
      if (isDependent) return 'border-slate-800/50 bg-slate-900/30 opacity-70 animate-shimmer';
      switch (field) {
        case 'alloyCarat': return 'border-pink-500/40 bg-pink-500/5';
        case 'alloyWeight': return 'border-orange-500/40 bg-orange-500/5';
        case 'targetCarat': return 'border-emerald-500/50 bg-emerald-500/5 shadow-[inset_0_0_10px_rgba(16,185,129,0.05)]';
        case 'totalWeight': return 'border-sky-500/40 bg-sky-500/5';
        default: return 'border-slate-800 bg-slate-900';
      }
    };

    return (
      <div
        onClick={handleClick}
        onDoubleClick={() => !isDisabled && !isCaratField(field) && (setLockedField(field), setActiveField(field), setInputStrings(p => ({ ...p, [field]: "" })), setState(p => ({ ...p, [field]: 0 })))}
        onTouchStart={(e) => touchStartX.current = isDisabled ? null : e.touches[0].clientX}
        onTouchEnd={handleTouchEnd}
        className={`p-1.5 sm:p-2 border-2 rounded-xl sm:rounded-2xl flex flex-col justify-center select-none h-full min-w-0 transition-all cursor-pointer relative overflow-hidden ${getFieldStyles()} ${isNavigationBlocked ? 'opacity-30' : ''}`}
      >
        <div className="text-[9px] sm:text-[11px] font-black text-slate-500 uppercase tracking-tight mb-0.5 flex justify-between items-center z-10 whitespace-nowrap overflow-hidden relative">
          <span className="flex items-center gap-1">{(isLocked || isDisabled) && <Lock className={`w-2.5 h-2.5 ${isDisabled ? 'text-slate-700' : 'text-red-500'}`} />}{label}{isDisabled ? " (FIXED)" : ""}</span>
          {isActive && !isLocked && <div className={`w-1.5 h-1.5 rounded-full bg-amber-500 animate-pulse ${isCarat ? 'absolute right-0' : ''}`} />}
        </div>
        <div className={`flex flex-1 items-center gap-1 ${isCarat ? 'justify-center' : 'justify-end'} relative min-w-0 px-1`}>
          <span className={`text-2xl sm:text-3xl md:text-4xl lg:text-5xl font-black truncate tracking-tighter ${isDisabled ? 'text-slate-700' :
              isLocked ? 'text-red-400' :
                isActive ? 'text-amber-400' :
                  isDependent ? `bg-gradient-to-r via-white bg-clip-text text-transparent bg-[length:200%_auto] animate-text-pan ${field === 'alloyWeight' ? 'from-orange-400 to-orange-400' :
                      field === 'goldWeight' ? 'from-amber-400 to-amber-400' :
                        field === 'totalWeight' ? 'from-sky-400 to-sky-400' :
                          field === 'targetCarat' ? 'from-emerald-300 to-emerald-300' :
                            field === 'alloyCarat' ? 'from-pink-300 to-pink-300' :
                              colorClass || 'text-slate-200'
                    }`
                    : colorClass || 'text-slate-200'
            }`}>
            {displayValue || (isActive ? "" : "0")}{isActive && <span className="inline-block w-0.5 h-6 sm:h-8 md:h-10 bg-amber-500 ml-0.5 animate-caret shadow-[0_0_8px_#f59e0b]" />}
          </span>
          <span className="text-[10px] sm:text-[12px] text-slate-600 font-black shrink-0 self-end mb-1.5">{suffix}</span>
        </div>
      </div >
    );
  };

  return (
    <div className="flex flex-col h-full w-full max-w-lg mx-auto overflow-hidden bg-slate-950 border border-slate-800/50 shadow-2xl relative select-none rounded-[2rem] sm:rounded-[2.5rem]">
      {/* Header Area */}
      <div className="h-[9%] flex flex-col justify-center items-center px-4 border-b border-slate-900 bg-slate-900/20">
        <h2 className="text-lg sm:text-xl font-black tracking-tighter text-white leading-tight">
          <span className="bg-gradient-to-r from-amber-200 via-amber-400 to-amber-600 bg-clip-text text-transparent uppercase">Alloy Master Pro</span>
        </h2>
        <div className="mt-0.5 text-[7px] sm:text-[8px] font-black text-slate-600 uppercase tracking-[0.2em]">Metallurgy Precision Engine</div>
      </div>

      {/* 3-Row Table Interface - Responsive Grid */}
      <div className="h-[40%] grid grid-cols-[38%_62%] grid-rows-3 gap-1.5 sm:gap-2 p-2 sm:p-4">
        <DisplayField label="Base Carat" field="goldCarat" value={state.goldCarat} suffix="%" colorClass="text-amber-200" />
        <DisplayField label="Base weight" field="goldWeight" value={state.goldWeight} suffix="g" colorClass="text-amber-400" />
        <DisplayField label="Alloy Carat" field="alloyCarat" value={state.alloyCarat} suffix="%" colorClass="text-pink-300" />
        <DisplayField label="Alloy weight" field="alloyWeight" value={state.alloyWeight} suffix="g" colorClass="text-orange-400" />
        <DisplayField label="Goal Carat" field="targetCarat" value={state.targetCarat} suffix="%" colorClass="text-emerald-300" />
        <DisplayField label="Goal weight" field="totalWeight" value={state.totalWeight} suffix="g" colorClass="text-sky-400" />
      </div>

      {/* Status Bar */}
      <div className={`h-[6%] px-3 sm:px-6 flex justify-between items-center transition-colors border-y border-slate-900 text-[8px] sm:text-[10px] ${error || lockedField ? 'bg-red-950/20 text-red-400' : 'bg-slate-900/50 text-slate-500'}`}>
        <div className="flex items-center gap-1 font-bold">
          {error ? <><AlertCircle className="w-2.5 h-2.5 text-red-500" /> {error.toUpperCase()}</> : lockedField ? <><Lock className="w-2.5 h-2.5" /> ENTRY REQUIRED</> : <><Layers className="w-2.5 h-2.5 text-amber-500" /> {isEnriching ? 'ENRICHING MODE' : 'DILUTING MODE'}</>}
        </div>
        <div className="text-[7px] sm:text-[8px] text-slate-600 font-bold italic tracking-tight">{isEnriching ? 'Swipe ⌫ to Reset Field' : 'Alloy auto-locked to 0.00%'}</div>
      </div>

      {/* Keyboard Area */}
      <div className="flex-1 bg-slate-950 px-3 py-2 sm:px-5 sm:py-4 grid grid-cols-3 grid-rows-4 gap-1.5 sm:gap-3 mb-1">
        <KeyboardButton val="1" /> <KeyboardButton val="2" /> <KeyboardButton val="3" />
        <KeyboardButton val="4" /> <KeyboardButton val="5" /> <KeyboardButton val="6" />
        <KeyboardButton val="7" /> <KeyboardButton val="8" /> <KeyboardButton val="9" />
        <KeyboardButton val="." /> <KeyboardButton val="0" /> <KeyboardButton val="backspace" isAction label={<Delete className="w-6 h-6 sm:w-8 sm:h-8 md:w-10 md:h-10" />} />
      </div>

      <style dangerouslySetInnerHTML={{
        __html: `
        @keyframes caret { 0%, 100% { opacity: 1; } 50% { opacity: 0; } }
        .animate-caret { animation: caret 1s step-end infinite; }
        @keyframes glow-soft { 0%, 100% { box-shadow: 0 0 5px rgba(245, 158, 11, 0.1); border-color: rgba(245, 158, 11, 0.4); } 50% { box-shadow: 0 0 12px rgba(245, 158, 11, 0.3); border-color: rgba(245, 158, 11, 1); } }
        .animate-glow-soft { animation: glow-soft 2s ease-in-out infinite; }
        @keyframes glow-alert { 0%, 100% { box-shadow: 0 0 5px rgba(239, 68, 68, 0.1); border-color: rgba(239, 68, 68, 0.4); } 50% { box-shadow: 0 0 12px rgba(239, 68, 68, 0.3); border-color: rgba(239, 68, 68, 1); background-color: rgba(239, 68, 68, 0.1); } }
        .animate-glow-alert { animation: glow-alert 1.5s ease-in-out infinite; }
        
        @keyframes shake-pause {
          0% { transform: translateY(0); }
          4% { transform: translateY(-2px); }
          8% { transform: translateY(2px); }
          12% { transform: translateY(-2px); }
          16% { transform: translateY(2px); }
          20% { transform: translateY(0); }
          100% { transform: translateY(0); }
        }
        .animate-shake-pause { animation: shake-pause 2.5s cubic-bezier(0.36, 0.07, 0.19, 0.97) infinite; }
        
        @keyframes shimmer {
          0% { transform: translateX(-150%); }
          100% { transform: translateX(150%); }
        }
        .animate-shimmer::before {
          content: "";
          position: absolute;
          top: 0; left: 0; width: 100%; height: 100%;
          background: linear-gradient(90deg, transparent, rgba(255,255,255,0.08), transparent);
          animation: shimmer 1.5s infinite linear;
          pointer-events: none;
        }
      `}} />
    </div>
  );
};

export default GoldCalculator;
