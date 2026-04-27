
import React, { useState } from 'react';
import { GoogleGenAI } from "@google/genai";
import { ImageSize } from '../types';
import { Loader2, Download, Image as ImageIcon, Wand2, Info } from 'lucide-react';

const AIDesignGenerator: React.FC = () => {
  const [prompt, setPrompt] = useState('');
  const [size, setSize] = useState<ImageSize>('1K');
  const [loading, setLoading] = useState(false);
  const [generatedImage, setGeneratedImage] = useState<string | null>(null);
  const [needsApiKey, setNeedsApiKey] = useState(false);

  // Fix: Added skipCheck parameter to mitigate potential race condition with hasSelectedApiKey() immediately after openSelectKey()
  const generate = async (skipCheck = false) => {
    if (!prompt) return;

    setLoading(true);
    setGeneratedImage(null);

    try {
      if (!skipCheck) {
        const hasKey = await window.aistudio.hasSelectedApiKey();
        if (!hasKey) {
          setNeedsApiKey(true);
          setLoading(false);
          return;
        }
      }

      // Fix: Always create a new GoogleGenAI instance right before making an API call to ensure latest API key usage
      const ai = new GoogleGenAI({ apiKey: process.env.API_KEY });
      const response = await ai.models.generateContent({
        model: 'gemini-3-pro-image-preview',
        contents: {
          parts: [{ text: `A high-end luxury jewelry piece, professional photography, studio lighting, detailed craftsmanship. Description: ${prompt}` }],
        },
        config: {
          imageConfig: {
            aspectRatio: "1:1",
            imageSize: size
          }
        },
      });

      // Fix: Iterate through all parts to find the image part as per SDK best practices
      const candidates = response.candidates || [];
      const parts = candidates[0]?.content?.parts || [];
      for (const part of parts) {
        if (part.inlineData) {
          const imageUrl = `data:image/png;base64,${part.inlineData.data}`;
          setGeneratedImage(imageUrl);
          break;
        }
      }
    } catch (error: any) {
      console.error(error);
      // Fix: If request fails with "Requested entity was not found", reset state to prompt user for key selection again
      if (error?.message?.includes('Requested entity was not found')) {
        setNeedsApiKey(true);
      }
    } finally {
      setLoading(false);
    }
  };

  const openKeySelector = async () => {
    // Fix: Trigger openSelectKey and assume success to mitigate race conditions when proceeding
    await window.aistudio.openSelectKey();
    setNeedsApiKey(false);
    generate(true);
  };

  return (
    <div className="animate-in slide-in-from-bottom-4 duration-500">
      <div className="mb-8">
        <h2 className="text-3xl font-bold text-slate-100 mb-2">Jewelry Design Studio</h2>
        <p className="text-slate-400">Use Nano Banana Pro to visualize custom jewelry concepts with 4K clarity.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <div className="space-y-6">
          <div className="bg-slate-900 border border-slate-800 p-6 rounded-2xl shadow-xl">
            <div className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-400 mb-2">Concept Description</label>
                <textarea
                  value={prompt}
                  onChange={(e) => setPrompt(e.target.value)}
                  placeholder="e.g., A 24K gold filigree pendant with an emerald centerpiece, Victorian style..."
                  className="w-full bg-slate-950 border border-slate-700 rounded-xl p-4 text-slate-200 h-32 focus:ring-2 focus:ring-amber-500/20 focus:border-amber-500/50 transition-all"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-slate-400 mb-2">Output Resolution</label>
                <div className="grid grid-cols-3 gap-3">
                  {(['1K', '2K', '4K'] as ImageSize[]).map((s) => (
                    <button
                      key={s}
                      onClick={() => setSize(s)}
                      className={`py-2 px-4 rounded-lg border transition-all ${
                        size === s
                          ? 'bg-amber-500/20 border-amber-500 text-amber-400'
                          : 'bg-slate-950 border-slate-700 text-slate-400 hover:border-slate-500'
                      }`}
                    >
                      {s}
                    </button>
                  ))}
                </div>
              </div>

              {needsApiKey ? (
                <div className="p-4 bg-amber-500/10 border border-amber-500/30 rounded-xl space-y-3">
                  <p className="text-sm text-amber-200">
                    High-quality generation requires a paid API key from your GCP project.
                  </p>
                  <button
                    onClick={openKeySelector}
                    className="w-full bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold py-3 rounded-xl transition-colors"
                  >
                    Select API Key
                  </button>
                  <a 
                    href="https://ai.google.dev/gemini-api/docs/billing" 
                    target="_blank" 
                    rel="noreferrer"
                    className="block text-center text-xs text-amber-400/60 hover:underline"
                  >
                    About Billing Setup
                  </a>
                </div>
              ) : (
                <button
                  onClick={() => generate()}
                  disabled={loading || !prompt}
                  className="w-full bg-amber-500 hover:bg-amber-600 disabled:opacity-50 disabled:cursor-not-allowed text-slate-950 font-bold py-4 rounded-xl flex items-center justify-center gap-2 transition-all"
                >
                  {loading ? (
                    <Loader2 className="w-5 h-5 animate-spin" />
                  ) : (
                    <Wand2 className="w-5 h-5" />
                  )}
                  {loading ? 'Crafting Concept...' : 'Generate Design'}
                </button>
              )}
            </div>
          </div>

          <div className="bg-slate-900/50 p-6 rounded-2xl border border-slate-800 flex items-start gap-3">
            <Info className="w-5 h-5 text-sky-400 mt-1 shrink-0" />
            <div className="text-sm text-slate-400">
              <p className="font-semibold text-slate-200 mb-1">Expert Tip</p>
              Be specific about materials (24K gold, platinum, rose gold) and style (Art Deco, Minimalist, Baroque) for the best results.
            </div>
          </div>
        </div>

        <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden min-h-[400px] flex flex-col items-center justify-center relative bg-[radial-gradient(circle_at_center,_var(--tw-gradient-stops))] from-slate-800/20 to-transparent">
          {generatedImage ? (
            <>
              <img src={generatedImage} alt="AI Generated Jewelry" className="w-full h-full object-contain" />
              <div className="absolute bottom-4 right-4 flex gap-2">
                <a
                  href={generatedImage}
                  download="jewelry-design.png"
                  className="bg-slate-950/80 backdrop-blur text-white p-3 rounded-full hover:bg-slate-900 transition-colors border border-white/10"
                >
                  <Download className="w-5 h-5" />
                </a>
              </div>
            </>
          ) : (
            <div className="text-center p-8 space-y-4">
              <div className="w-20 h-20 bg-slate-800 rounded-full flex items-center justify-center mx-auto mb-4">
                {loading ? (
                  <Loader2 className="w-10 h-10 text-amber-500 animate-spin" />
                ) : (
                  <ImageIcon className="w-10 h-10 text-slate-600" />
                )}
              </div>
              <p className="text-slate-400 max-w-xs mx-auto">
                {loading 
                  ? "Our AI is meticulously rendering your custom jewelry piece..." 
                  : "Enter a design prompt to see it come to life in breathtaking detail."}
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default AIDesignGenerator;
