
import React, { useState } from 'react';
import { GoogleGenAI } from "@google/genai";
import { Loader2, Download, Box, Layout, Smartphone, Wand2, Info } from 'lucide-react';

const BrandAssets: React.FC = () => {
  const [loading, setLoading] = useState(false);
  const [generatedIcon, setGeneratedIcon] = useState<string | null>(null);
  const [needsApiKey, setNeedsApiKey] = useState(false);
  const [selectedStyle, setSelectedStyle] = useState('Premium Molten');

  const ICON_STYLES = [
    { 
      name: 'Premium Molten', 
      prompt: 'A professional 3D mobile app icon for a Gold Calculator. A glowing molten gold liquid inside a sleek dark metallic crucible, premium aesthetic, high contrast between deep obsidian and bright vibrant gold, soft studio lighting, centered composition, high quality, minimal yet extremely rich.' 
    },
    { 
      name: 'Geometric 3D', 
      prompt: 'Minimalist 3D app icon, high-gloss gold ingot shaped into a modern mathematical symbol for alloy. Deep slate background with professional drop shadows, 4K render, sharp edges, metallic reflections, catchy and bold.' 
    },
    { 
      name: 'Abstract Craft', 
      prompt: 'Artistic 3D mobile app icon for jewelry smiths. Abstract representation of a jeweler hammer hitting a golden spark. Vibrant amber and gold gradients, cinematic lighting, professional mobile icon design, extremely catchy and high end.' 
    }
  ];

  const generateIcon = async (skipCheck = false) => {
    setLoading(true);
    setGeneratedIcon(null);

    try {
      if (!skipCheck) {
        const hasKey = await window.aistudio.hasSelectedApiKey();
        if (!hasKey) {
          setNeedsApiKey(true);
          setLoading(false);
          return;
        }
      }

      const style = ICON_STYLES.find(s => s.name === selectedStyle) || ICON_STYLES[0];
      const ai = new GoogleGenAI({ apiKey: process.env.API_KEY });
      const response = await ai.models.generateContent({
        model: 'gemini-3-pro-image-preview',
        contents: {
          parts: [{ text: style.prompt }],
        },
        config: {
          imageConfig: {
            aspectRatio: "1:1",
            imageSize: "1K"
          }
        },
      });

      const candidates = response.candidates || [];
      const parts = candidates[0]?.content?.parts || [];
      for (const part of parts) {
        if (part.inlineData) {
          const imageUrl = `data:image/png;base64,${part.inlineData.data}`;
          setGeneratedIcon(imageUrl);
          break;
        }
      }
    } catch (error: any) {
      console.error(error);
      if (error?.message?.includes('Requested entity was not found')) {
        setNeedsApiKey(true);
      }
    } finally {
      setLoading(false);
    }
  };

  const openKeySelector = async () => {
    await window.aistudio.openSelectKey();
    setNeedsApiKey(false);
    generateIcon(true);
  };

  return (
    <div className="animate-in fade-in slide-in-from-bottom-6 duration-700">
      <div className="mb-8">
        <h2 className="text-3xl font-black text-slate-100 mb-2 flex items-center gap-3">
          <Box className="w-8 h-8 text-amber-500" />
          Brand Identity Studio
        </h2>
        <p className="text-slate-400 font-medium">Create catchy, professional icons and marketing assets for your Google Play Store listing.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 items-start">
        <div className="space-y-6">
          <div className="bg-slate-900 border border-slate-800 p-6 rounded-3xl shadow-2xl relative overflow-hidden group">
            <div className="absolute top-0 right-0 p-4 opacity-10 group-hover:opacity-20 transition-opacity">
              <Wand2 className="w-20 h-20 text-amber-500" />
            </div>
            
            <div className="relative z-10 space-y-5">
              <div>
                <label className="block text-sm font-bold text-amber-500/80 uppercase tracking-widest mb-3">Choose Brand Aesthetic</label>
                <div className="grid grid-cols-1 gap-3">
                  {ICON_STYLES.map((style) => (
                    <button
                      key={style.name}
                      onClick={() => setSelectedStyle(style.name)}
                      className={`p-4 rounded-2xl border text-left transition-all ${
                        selectedStyle === style.name
                          ? 'bg-amber-500/10 border-amber-500 text-amber-400 shadow-[0_0_15px_rgba(245,158,11,0.1)]'
                          : 'bg-slate-950 border-slate-700 text-slate-500 hover:border-slate-500 hover:text-slate-300'
                      }`}
                    >
                      <p className="font-black text-lg mb-1">{style.name}</p>
                      <p className="text-xs opacity-70 line-clamp-1 italic">{style.prompt}</p>
                    </button>
                  ))}
                </div>
              </div>

              {needsApiKey ? (
                <div className="p-5 bg-amber-500/10 border border-amber-500/30 rounded-2xl space-y-4">
                  <div className="flex gap-3">
                    <Info className="w-5 h-5 text-amber-400 shrink-0" />
                    <p className="text-sm text-amber-200/90 leading-relaxed">
                      To generate professional high-resolution icons, please select your paid API key.
                    </p>
                  </div>
                  <button
                    onClick={openKeySelector}
                    className="w-full bg-gradient-to-r from-amber-400 to-amber-600 hover:from-amber-300 hover:to-amber-500 text-slate-950 font-black py-4 rounded-2xl transition-all shadow-lg shadow-amber-500/20 active:scale-[0.98]"
                  >
                    Connect API Key
                  </button>
                </div>
              ) : (
                <button
                  onClick={() => generateIcon()}
                  disabled={loading}
                  className="w-full bg-gradient-to-r from-amber-400 to-amber-600 hover:from-amber-300 hover:to-amber-500 disabled:opacity-50 disabled:cursor-not-allowed text-slate-950 font-black py-5 rounded-2xl flex items-center justify-center gap-3 transition-all shadow-xl shadow-amber-500/10 active:scale-[0.98]"
                >
                  {loading ? (
                    <Loader2 className="w-6 h-6 animate-spin" />
                  ) : (
                    <Wand2 className="w-6 h-6" />
                  )}
                  {loading ? 'Designing Brand...' : 'Generate Catchy Icon'}
                </button>
              )}
            </div>
          </div>

          <div className="bg-slate-900/50 p-6 rounded-3xl border border-slate-800 flex items-start gap-4">
            <div className="p-2 bg-sky-500/10 rounded-xl">
              <Smartphone className="w-6 h-6 text-sky-400" />
            </div>
            <div className="text-sm text-slate-400">
              <p className="font-black text-slate-200 uppercase tracking-tight mb-1">Google Play Ready</p>
              These icons are generated in a centered 1:1 format, making them perfect for the 512x512 Google Play Store requirement.
            </div>
          </div>
        </div>

        <div className="space-y-6">
          <div className="bg-slate-900 border border-slate-800 rounded-[2.5rem] overflow-hidden min-h-[450px] flex flex-col relative shadow-2xl">
             <div className="p-4 bg-slate-800/50 border-b border-slate-700/50 flex items-center justify-between">
                <span className="text-[10px] font-black uppercase tracking-[0.2em] text-slate-500">Play Store Preview</span>
                <Layout className="w-4 h-4 text-slate-600" />
             </div>
             
             <div className="flex-1 flex flex-col items-center justify-center p-8 bg-[radial-gradient(circle_at_center,_#1e293b_0%,_#020617_100%)]">
                {generatedIcon ? (
                  <div className="relative group">
                    <div className="absolute -inset-1 bg-gradient-to-r from-amber-500 to-amber-700 rounded-[2.5rem] blur opacity-25 group-hover:opacity-40 transition duration-1000"></div>
                    <img 
                      src={generatedIcon} 
                      alt="Brand Icon" 
                      className="relative w-64 h-64 rounded-[2.5rem] shadow-2xl border-4 border-slate-800 object-cover" 
                    />
                    <div className="absolute top-4 right-4 flex gap-2">
                       <a
                        href={generatedIcon}
                        download="gold-calculator-icon.png"
                        className="p-3 bg-white/10 backdrop-blur-md rounded-full border border-white/20 hover:bg-white/20 transition-all text-white"
                      >
                        <Download className="w-5 h-5" />
                      </a>
                    </div>
                  </div>
                ) : (
                  <div className="text-center space-y-6">
                    <div className="w-32 h-32 bg-slate-950 border-2 border-dashed border-slate-800 rounded-[2.5rem] flex items-center justify-center mx-auto transition-transform hover:scale-105">
                      {loading ? <Loader2 className="w-10 h-10 text-amber-500 animate-spin" /> : <Box className="w-10 h-10 text-slate-800" />}
                    </div>
                    <div className="space-y-2">
                      <p className="text-slate-300 font-black text-xl">Design Your Identity</p>
                      <p className="text-slate-500 text-sm max-w-[200px] mx-auto">Click generate to create your premium Google Play app icon.</p>
                    </div>
                  </div>
                )}
             </div>

             <div className="p-6 bg-slate-950 flex flex-col items-center">
                <div className="w-full h-12 bg-slate-900 rounded-full flex items-center px-4 gap-3 border border-slate-800">
                   <div className="w-3 h-3 rounded-full bg-slate-700" />
                   <div className="flex-1 h-2 bg-slate-800 rounded-full" />
                   <div className="w-6 h-6 rounded-full bg-slate-700" />
                </div>
                <div className="mt-4 text-[9px] font-black text-slate-700 uppercase tracking-widest">Smartphone Dock Simulation</div>
             </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default BrandAssets;
