import React, { useState } from 'react';
import { X, Trash2, Loader2, Plus } from 'lucide-react';
import { Post, ProductCondition } from '../../types';
import { compressImage } from '../../utils/imageCompressor';
import { PostFont, parsePostDescription, formatPostDescription } from '../../utils/fontHelper';

interface EditPostModalProps {
  post: Post | null;
  onClose: () => void;
  onSave: (updatedData: {
    title: string;
    description: string;
    price?: number;
    condition?: ProductCondition;
    negotiable?: boolean;
    mediaUrls?: string[];
  }) => Promise<void> | void;
}

export const EditPostModal: React.FC<EditPostModalProps> = ({ post, onClose, onSave }) => {
  if (!post) return null;

  const isMercado = post.type === 'mercado';

  const { font: initialFont, text: initialDesc } = parsePostDescription(post.description || '');

  const [title, setTitle] = useState(post.title || '');
  const [description, setDescription] = useState(initialDesc);
  const [selectedFont, setSelectedFont] = useState<PostFont>(initialFont);
  const [price, setPrice] = useState<string>(post.price !== undefined && post.price !== null ? String(post.price) : '');
  const [condition, setCondition] = useState<ProductCondition>(post.condition || 'Usado');
  const [negotiable, setNegotiable] = useState<boolean>(post.negotiable ?? true);
  const [mediaUrls, setMediaUrls] = useState<string[]>(post.mediaUrls || []);
  const [isSaving, setIsSaving] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const handleImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files;
    if (!files || files.length === 0) return;

    if ((mediaUrls || []).length + (files || []).length > 5) {
      setErrorMsg('Máximo de 5 imagens permitidas.');
      return;
    }

    try {
      const newUrls: string[] = [];
      for (let i = 0; i < files.length; i++) {
        const file = files[i];
        if (file.type.startsWith('image/')) {
          const compressed = await compressImage(file);
          newUrls.push(compressed);
        }
      }
      setMediaUrls((prev) => [...prev, ...newUrls]);
    } catch (err) {
      console.error('Error uploading image:', err);
    }
  };

  const handleRemoveImage = (index: number) => {
    setMediaUrls((prev) => prev.filter((_, i) => i !== index));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!description.trim() && !title.trim()) {
      setErrorMsg('O título ou a descrição é obrigatório.');
      return;
    }

    setIsSaving(true);
    setErrorMsg('');

    try {
      const payload: any = {
        title: title.trim(),
        description: formatPostDescription(description.trim(), selectedFont),
        mediaUrls
      };

      if (isMercado) {
        payload.price = price ? Number(price) : undefined;
        payload.condition = condition;
        payload.negotiable = negotiable;
      }

      await onSave(payload);
      onClose();
    } catch (err: any) {
      setErrorMsg(err?.message || 'Erro ao guardar as alterações.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4 animate-in fade-in">
      <div className="bg-white rounded-3xl p-6 max-w-md w-full shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between border-b border-gray-100 pb-3">
          <h3 className="font-extrabold text-base text-gray-900">
            {isMercado ? 'Editar Anúncio no Mercado' : `Editar Publicação (${post.type === 'mundo' ? 'Mundo' : 'Comunidade'})`}
          </h3>
          <button
            onClick={onClose}
            className="p-1.5 text-gray-400 hover:text-gray-600 hover:bg-gray-100 rounded-full transition-colors cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {errorMsg && (
          <div className="p-3 bg-red-50 text-red-700 rounded-2xl text-xs font-bold">
            {errorMsg}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          {/* Título / Nome do produto */}
          <div>
            <label className="text-xs font-bold text-gray-700 block mb-1">
              {isMercado ? 'Nome do Produto / Título' : 'Título'}
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder={isMercado ? 'Ex: iPhone 13 Pro 128GB' : 'Título da publicação'}
              className="w-full px-3.5 py-2.5 border border-gray-200 rounded-2xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 outline-none"
            />
          </div>

          {/* Se for Mercado: Preço, Estado, Negociável */}
          {isMercado && (
            <>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-bold text-gray-700 block mb-1">Preço (Kz)</label>
                  <input
                    type="number"
                    value={price}
                    onChange={(e) => setPrice(e.target.value)}
                    placeholder="Ex: 150000"
                    className="w-full px-3.5 py-2.5 border border-gray-200 rounded-2xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 outline-none"
                  />
                </div>

                <div>
                  <label className="text-xs font-bold text-gray-700 block mb-1">Estado</label>
                  <select
                    value={condition}
                    onChange={(e) => setCondition(e.target.value as ProductCondition)}
                    className="w-full px-3.5 py-2.5 border border-gray-200 rounded-2xl text-xs font-bold focus:ring-2 focus:ring-indigo-500 outline-none bg-white cursor-pointer"
                  >
                    <option value="Novo">Novo</option>
                    <option value="Usado">Usado</option>
                    <option value="Antigo">Antigo</option>
                  </select>
                </div>
              </div>

              <div className="flex items-center gap-2 pt-1">
                <input
                  type="checkbox"
                  id="edit-negotiable"
                  checked={negotiable}
                  onChange={(e) => setNegotiable(e.target.checked)}
                  className="w-4 h-4 text-indigo-600 rounded border-gray-300 focus:ring-indigo-500 cursor-pointer"
                />
                <label htmlFor="edit-negotiable" className="text-xs font-bold text-gray-700 cursor-pointer">
                  Preço Negociável
                </label>
              </div>
            </>
          )}

          {/* Descrição */}
          <div>
            <label className="text-xs font-bold text-gray-700 block mb-1">Descrição</label>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Escreva os detalhes da publicação..."
              rows={4}
              className="w-full p-3.5 border border-gray-200 rounded-2xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 outline-none"
            />
          </div>

          {/* Tipo de Letra (Estilo / Fonte) */}
          <div>
            <label className="text-xs font-bold text-gray-700 block mb-1.5">Tipo de Letra (Estilo / Fonte)</label>
            <div className="grid grid-cols-3 gap-2">
              {(['sans', 'serif', 'mono'] as const).map((f) => (
                <button
                  key={f}
                  type="button"
                  disabled={isSaving}
                  onClick={() => setSelectedFont(f)}
                  className={`py-2 px-3 border rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center gap-0.5 cursor-pointer ${
                    selectedFont === f
                      ? 'border-indigo-500 bg-indigo-50 text-indigo-600 shadow-xs scale-[1.02]'
                      : 'border-gray-200 bg-white hover:bg-gray-50 text-gray-700'
                  }`}
                >
                  <span className={`text-sm ${
                    f === 'sans' ? 'font-sans font-black' : f === 'serif' ? 'font-serif italic font-black' : 'font-mono font-black'
                  }`}>
                    Aa
                  </span>
                  <span className="text-[9px] font-medium text-gray-500 block leading-none">
                    {f === 'sans' ? 'Padrão' : f === 'serif' ? 'Elegante' : 'Retro'}
                  </span>
                </button>
              ))}
            </div>
          </div>

          {/* Imagens */}
          <div>
            <label className="text-xs font-bold text-gray-700 block mb-1">Imagens</label>
            <div className="grid grid-cols-4 gap-2">
              {(mediaUrls || []).map((url, idx) => (
                <div key={idx} className="relative aspect-square rounded-2xl overflow-hidden border border-gray-200 group">
                  <img src={url} alt={`Mídia ${idx + 1}`} className="w-full h-full object-cover" />
                  <button
                    type="button"
                    onClick={() => handleRemoveImage(idx)}
                    className="absolute top-1 right-1 bg-red-500 text-white p-1 rounded-full shadow-md opacity-90 hover:opacity-100 cursor-pointer"
                    title="Remover imagem"
                  >
                    <Trash2 className="w-3 h-3" />
                  </button>
                </div>
              ))}

              {mediaUrls.length < 5 && (
                <label className="aspect-square rounded-2xl border-2 border-dashed border-gray-300 hover:border-indigo-500 flex flex-col items-center justify-center cursor-pointer text-gray-400 hover:text-indigo-600 transition-colors">
                  <Plus className="w-5 h-5 mb-1" />
                  <span className="text-[10px] font-bold">Adicionar</span>
                  <input
                    type="file"
                    accept="image/*"
                    multiple
                    onChange={handleImageUpload}
                    className="hidden"
                  />
                </label>
              )}
            </div>
          </div>

          {/* Botões */}
          <div className="flex gap-2 pt-3">
            <button
              type="button"
              onClick={onClose}
              disabled={isSaving}
              className="flex-1 py-3 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-2xl transition-colors cursor-pointer"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={isSaving}
              className="flex-1 py-3 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-2xl transition-colors shadow-xs flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-50"
            >
              {isSaving ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>A guardar...</span>
                </>
              ) : (
                <span>Guardar Alterações</span>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
