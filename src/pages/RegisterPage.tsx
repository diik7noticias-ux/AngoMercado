import { setStoredCurrentUser, getStoredCurrentUser } from '../services/userService';
import { useNavigate } from "react-router-dom";
import { apiFetch, parseResponse } from "../utils/api";
import React, { useState, useEffect } from 'react';
import { ArrowLeft, Check, Camera, MapPin, KeyRound, AlertCircle, User as UserIcon, Loader2 } from 'lucide-react';
import { User, Country, Province, Municipality } from '../types';
import { COUNTRIES, PROVINCES, MUNICIPALITIES, INITIAL_NEIGHBORHOODS } from '../data/geoData';
import { compressImage } from '../utils/imageCompressor';

import { KonexaoLogo } from '../components/ui/KonexaoLogo';

interface RegisterPageProps {
  onRegisterSuccess: (user: User) => void;
  onNavigateLogin?: () => void;
  onNavigateWelcome?: () => void;
}

export const RegisterPage: React.FC<RegisterPageProps> = ({
  onRegisterSuccess,
  onNavigateLogin,
  onNavigateWelcome
}) => {
  const navigate = useNavigate();
  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [errorMsg, setErrorMsg] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  // Step 1 State
  const [fullName, setFullName] = useState('');
  const [securityAnswer, setSecurityAnswer] = useState('');
  const [birthday, setBirthday] = useState('');
  const [gender, setGender] = useState<'Masculino' | 'Feminino' | 'Outro' | ''>('');
  const [maritalStatus, setMaritalStatus] = useState<'Solteiro' | 'Casado' | 'Noivo' | 'Procurando' | ''>('');
  const [profilePhotoUrl, setProfilePhotoUrl] = useState('');

  // Step 2 State (Location)
  const [selectedCountry, setSelectedCountry] = useState<Country | null>(COUNTRIES[0]);
  
  // Dynamic placeholders based on hierarchy_labels if available, else fallback
  const getLabel = (level: 'nivel1' | 'nivel2' | 'nivel3') => {
    const labels = (selectedCountry as any)?.hierarchy_labels || {};
    if (labels[level]) return labels[level];
    const fallbacks = {
      nivel1: 'Província / Estado',
      nivel2: 'Município / Concelho',
      nivel3: 'Bairro / Freguesia'
    };
    return fallbacks[level];
  };

  const [selectedProvince, setSelectedProvince] = useState<Province | null>(PROVINCES[0]);
  const [provinceQuery, setProvinceQuery] = useState('Luanda');

  const [selectedMunicipality, setSelectedMunicipality] = useState<Municipality | null>(MUNICIPALITIES[0]);
  const [municipalityQuery, setMunicipalityQuery] = useState('Talatona');

  const [neighborhoodName, setNeighborhoodName] = useState('Kilamba');
  const [neighborhoodSuggestions, setNeighborhoodSuggestions] = useState<string[]>([]);

  // Step 3 State
  const [phone, setPhone] = useState('');
  const [confirmPhone, setConfirmPhone] = useState('');
  const [pin, setPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [tier, setTier] = useState<'base' | 'verificado' | 'empresa'>('base');

  // Handle Photo Upload
  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      try {
        const compressed = await compressImage(e.target.files[0]);
        setProfilePhotoUrl(compressed);
      } catch (err) {
        console.error('Error compressing image:', err);
      }
    }
  };

  // Filter Province options based on selected Country
  const availableProvinces = PROVINCES.filter(
    (p) => !selectedCountry || p.countryId === selectedCountry.id
  );

  // Filter Municipality options based on selected Province
  const availableMunicipalities = MUNICIPALITIES.filter(
    (m) => !selectedProvince || m.provinceId === selectedProvince.id
  );

  // Auto-suggest neighborhoods when >= 3 letters typed
  useEffect(() => {
    if (neighborhoodName.trim().length >= 3 && selectedMunicipality) {
      const matches = INITIAL_NEIGHBORHOODS.filter(
        (n) =>
          n.municipalityId === selectedMunicipality.id &&
          n.name.toLowerCase().includes(neighborhoodName.toLowerCase())
      ).map((n) => n.name);
      setNeighborhoodSuggestions(matches.length > 0 ? matches : [neighborhoodName.trim()]);
    } else if (neighborhoodName.trim().length >= 3) {
      const matches = INITIAL_NEIGHBORHOODS.filter((n) =>
        n.name.toLowerCase().includes(neighborhoodName.toLowerCase())
      ).map((n) => n.name);
      setNeighborhoodSuggestions(matches);
    } else {
      setNeighborhoodSuggestions([]);
    }
  }, [neighborhoodName, selectedMunicipality]);

  // Step 1 Validation
  const validateStep1 = () => {
    setErrorMsg('');
    const words = fullName.trim().split(/\s+/);
    if (words.length < 2) {
      setErrorMsg('O Nome Completo deve ter no mínimo 2 palavras.');
      return false;
    }
    if (!securityAnswer.trim()) {
      setErrorMsg('A pergunta de segurança (nome da pessoa mais próxima) é obrigatória.');
      return false;
    }
    if (!birthday) {
      setErrorMsg('A Data de Nascimento / Aniversário é obrigatória.');
      return false;
    }
    if (!gender) {
      setErrorMsg('Por favor, selecione o seu Gênero.');
      return false;
    }
    return true;
  };

  const handleNextStep1 = () => {
    if (validateStep1()) {
      setStep(2);
    }
  };

  // Step 2 Validation
  const validateStep2 = () => {
    setErrorMsg('');
    if (!selectedCountry) {
      setErrorMsg('Por favor, selecione um País.');
      return false;
    }
    if (!selectedProvince) {
      setErrorMsg('Por favor, selecione uma Província/Estado.');
      return false;
    }
    if (!selectedMunicipality) {
      setErrorMsg('Por favor, selecione um Município/Concelho.');
      return false;
    }
    return true;
  };

  const handleNextStep2 = () => {
    if (validateStep2()) {
      setStep(3);
    }
  };

  // Step 3 Submit
  const handleSubmitRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');

    if (phone !== confirmPhone) {
      setErrorMsg('Os números de contacto introduzidos não coincidem.');
      setConfirmPhone('');
      return;
    }

    if (pin.length !== 6 || pin !== confirmPin) {
      setErrorMsg('Os PINs de 6 dígitos introduzidos não coincidem.');
      setConfirmPin('');
      return;
    }

    setIsLoading(true);

    try {
      const res = await apiFetch('/api/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          fullName,
          securityAnswer,
          birthday,
          gender,
          maritalStatus,
          profilePhotoUrl,
          countryId: selectedCountry?.id,
          countryName: selectedCountry?.name,
          provinceId: selectedProvince?.id,
          provinceName: selectedProvince?.name,
          municipalityId: selectedMunicipality?.id,
          municipalityName: selectedMunicipality?.name,
          neighborhoodName: neighborhoodName || 'Central',
          phone,
          pin,
          tier
        })
      });

      const data = await parseResponse(res);

      if (!res.ok) {
        setErrorMsg(data.error || 'Erro ao criar conta.');
        setIsLoading(false);
        return;
      }

      if (data.token) { localStorage.setItem('auth_token', data.token); }
      setStoredCurrentUser(data.user);
      onRegisterSuccess(data.user);
    } catch (err: any) {
      let msg = err?.message || 'Erro ao ligar ao servidor de registo.';
      if (msg.includes('JSON') || msg.includes('Unexpected token') || msg.includes('SyntaxError')) {
        msg = 'Não foi possível comunicar com o servidor. Por favor, tente novamente mais tarde.';
      }
      setErrorMsg(msg);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col justify-between">
      {/* Topbar Fixed */}
      <header className="fixed top-0 left-0 right-0 z-30 bg-white/70 backdrop-blur-xl border-b border-gray-100 px-4 h-16 flex items-center justify-between max-w-md mx-auto w-full shadow-xs">
        <div className="flex items-center gap-2">
          <KonexaoLogo size={34} />
          <span className="font-black text-xl tracking-tight text-gray-900">Konexão</span>
        </div>

        <h2 className="font-bold text-sm text-gray-800">Cadastramento</h2>

        <button
          onClick={() => {
            if (step > 1) setStep((s) => (s - 1) as any);
            else navigate('/');
          }}
          className="text-xs font-bold text-gray-600 hover:text-gray-800 flex items-center gap-1"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Voltar</span>
        </button>
      </header>

      {/* Main Container */}
      <main className="max-w-md mx-auto w-full px-4 pt-20 pb-8 my-auto">
        <div className="bg-white rounded-3xl p-6 shadow-xl border border-gray-100">
          {/* Progress Indicator */}
          <div className="flex items-center justify-center gap-4 mb-6">
            {/* Step 1 */}
            <div className="flex flex-col items-center">
              <div
                className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors ${
                  step > 1
                    ? 'bg-green-500 text-white'
                    : step === 1
                    ? 'bg-indigo-500 text-white'
                    : 'bg-gray-200 text-gray-500'
                }`}
              >
                {step > 1 ? <Check className="w-4 h-4" /> : '1'}
              </div>
            </div>

            <div className={`h-1 w-12 rounded-full ${step > 1 ? 'bg-green-500' : 'bg-gray-200'}`} />

            {/* Step 2 */}
            <div className="flex flex-col items-center">
              <div
                className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors ${
                  step > 2
                    ? 'bg-green-500 text-white'
                    : step === 2
                    ? 'bg-indigo-500 text-white'
                    : 'bg-gray-200 text-gray-500'
                }`}
              >
                {step > 2 ? <Check className="w-4 h-4" /> : '2'}
              </div>
            </div>

            <div className={`h-1 w-12 rounded-full ${step > 2 ? 'bg-green-500' : 'bg-gray-200'}`} />

            {/* Step 3 */}
            <div className="flex flex-col items-center">
              <div
                className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors ${
                  step === 3 ? 'bg-indigo-500 text-white' : 'bg-gray-200 text-gray-500'
                }`}
              >
                3
              </div>
            </div>
          </div>

          {errorMsg && (
            <div className="mb-4 p-3 bg-red-50 border border-red-100 text-red-600 text-xs font-bold rounded-xl flex items-center gap-2">
              <AlertCircle className="w-4 h-4 flex-shrink-0" />
              <span>{errorMsg}</span>
            </div>
          )}

          {/* STEP 1: Identidade e Recuperação */}
          {step === 1 && (
            <div className="space-y-4">
              <div className="text-center mb-4">
                <h3 className="font-bold text-gray-900 text-lg">Passo 1 — Identidade</h3>
                <p className="text-xs text-gray-600">Quem é você? E quem está contigo?</p>
              </div>

              {/* Photo Upload */}
              <div className="flex flex-col items-center mb-4">
                <div className="relative group cursor-pointer">
                  {profilePhotoUrl ? (
                    <img
                      src={profilePhotoUrl}
                      alt="Foto de perfil"
                      className="w-24 h-24 rounded-full object-cover border-4 border-indigo-100 shadow-md"
                    />
                  ) : (
                    <div className="w-24 h-24 rounded-full bg-indigo-50 border-4 border-indigo-100 shadow-md flex items-center justify-center text-indigo-400">
                      <UserIcon className="w-10 h-10" />
                    </div>
                  )}
                  <label className="absolute bottom-0 right-0 bg-indigo-500 text-white p-2 rounded-full shadow-lg cursor-pointer hover:bg-indigo-600 transition-colors">
                    <Camera className="w-4 h-4" />
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handlePhotoUpload}
                      className="hidden"
                    />
                  </label>
                </div>
                <span className="text-[10px] text-gray-500 mt-1 font-medium">
                  Foto de perfil (opcional)
                </span>
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Nome Completo <span className="text-red-500">*</span>
                </label>
                <input
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Ex: Manuel António Silva"
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                  required
                />
                <p className="text-[10px] text-gray-500 mt-1">
                  Requerido no mínimo 2 nomes separados por espaço.
                </p>
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Nome da pessoa mais próxima a ti <span className="text-red-500">*</span>
                </label>
                <input
                  type="text"
                  value={securityAnswer}
                  onChange={(e) => setSecurityAnswer(e.target.value)}
                  placeholder="Ex: Nome da sua mãe, irmão ou melhor amigo"
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                  required
                />
                <p className="text-[10px] text-gray-500 mt-1">
                  Esta será a sua Pergunta de Segurança para recuperar o PIN se o esquecer.
                </p>
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Data de Nascimento / Aniversário <span className="text-red-500">*</span>
                </label>
                <input
                  type="date"
                  value={birthday}
                  onChange={(e) => setBirthday(e.target.value)}
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                  required
                />
                {birthday && (() => {
                  const bdate = new Date(birthday);
                  const today = new Date();
                  let age = today.getFullYear() - bdate.getFullYear();
                  const m = today.getMonth() - bdate.getMonth();
                  if (m < 0 || (m === 0 && today.getDate() < bdate.getDate())) {
                    age--;
                  }
                  const isAdult = age >= 18;
                  return (
                    <div className={`mt-2 p-2.5 rounded-xl border text-xs font-bold flex items-center justify-between ${
                      isAdult ? 'text-emerald-700 bg-emerald-50/70 border-emerald-100' : 'text-amber-700 bg-amber-50/70 border-amber-100'
                    }`}>
                      <span>Status de Idade:</span>
                      <span>{isAdult ? 'Maior de idade (Adulto)' : 'Menor de idade'} ({age} anos)</span>
                    </div>
                  );
                })()}
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Gênero <span className="text-red-500">*</span>
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {(['Masculino', 'Feminino', 'Outro'] as const).map((g) => (
                    <button
                      key={g}
                      type="button"
                      onClick={() => setGender(g)}
                      className={`py-2.5 px-3 rounded-xl border text-xs font-bold transition-all ${
                        gender === g
                          ? 'bg-indigo-500 text-white border-indigo-500 shadow-sm'
                          : 'bg-gray-50 text-gray-700 border-gray-200 hover:bg-gray-100'
                      }`}
                    >
                      {g}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Estado Civil <span className="text-gray-500 font-normal">(Opcional)</span>
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                  {(['Solteiro', 'Casado', 'Noivo', 'Procurando'] as const).map((ms) => (
                    <button
                      key={ms}
                      type="button"
                      onClick={() => setMaritalStatus(maritalStatus === ms ? '' : ms)}
                      className={`py-2.5 px-2 rounded-xl border text-xs font-bold transition-all text-center ${
                        maritalStatus === ms
                          ? 'bg-emerald-500 text-white border-emerald-500 shadow-sm'
                          : 'bg-gray-50 text-gray-700 border-gray-200 hover:bg-gray-100'
                      }`}
                    >
                      {ms}
                    </button>
                  ))}
                </div>
              </div>

              <button
                type="button"
                onClick={handleNextStep1}
                className="w-full mt-4 py-3.5 px-4 bg-indigo-500 hover:bg-indigo-600 text-white rounded-2xl font-bold text-sm shadow-md shadow-indigo-500/20 active:scale-95 transition-all"
              >
                Avançar
              </button>
            </div>
          )}

          {/* STEP 2: Localização Geográfica */}
          {step === 2 && (
            <div className="space-y-4">
              <div className="text-center mb-4">
                <h3 className="font-bold text-gray-900 text-lg">Passo 2 — Localização</h3>
                <p className="text-xs text-gray-600">Onde você está no mundo?</p>
              </div>

              {/* Country Autocomplete */}
              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  1. País <span className="text-red-500">*</span>
                </label>
                <select
                  value={selectedCountry?.id || ''}
                  onChange={(e) => {
                    const found = COUNTRIES.find((c) => c.id === e.target.value);
                    setSelectedCountry(found || null);
                    setSelectedProvince(null);
                    setSelectedMunicipality(null);
                  }}
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                >
                  {COUNTRIES.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>

              {/* Province Autocomplete */}
              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  2. Província / Estado <span className="text-red-500">*</span>
                </label>
                <select
                  value={selectedProvince?.id || ''}
                  onChange={(e) => {
                    const found = availableProvinces.find((p) => p.id === e.target.value);
                    setSelectedProvince(found || null);
                    setSelectedMunicipality(null);
                  }}
                  disabled={!selectedCountry}
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50 disabled:opacity-50"
                >
                  <option value="">-- Selecionar Província --</option>
                  {availableProvinces.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>
              </div>

              {/* Municipality Autocomplete */}
              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  3. Município / Concelho <span className="text-red-500">*</span>
                </label>
                <select
                  value={selectedMunicipality?.id || ''}
                  onChange={(e) => {
                    const found = availableMunicipalities.find((m) => m.id === e.target.value);
                    setSelectedMunicipality(found || null);
                  }}
                  disabled={!selectedProvince}
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50 disabled:opacity-50"
                >
                  <option value="">-- Selecionar Município --</option>
                  {availableMunicipalities.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.name}
                    </option>
                  ))}
                </select>
              </div>

              {/* Neighborhood Free Text + Suggestions */}
              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  4. Bairro / Freguesia (Livre)
                </label>
                <input
                  type="text"
                  value={neighborhoodName}
                  onChange={(e) => setNeighborhoodName(e.target.value)}
                  placeholder="Ex: Kilamba, Patriota, Zango..."
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                />

                {neighborhoodSuggestions.length > 0 && (
                  <div className="mt-1 flex flex-wrap gap-1.5">
                    {neighborhoodSuggestions.map((sug) => (
                      <button
                        key={sug}
                        type="button"
                        onClick={() => setNeighborhoodName(sug)}
                        className="px-2.5 py-1 bg-indigo-50 text-indigo-600 rounded-lg text-xs font-bold hover:bg-indigo-100"
                      >
                        + {sug}
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Account Tier Selection */}
              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1.5">
                  5. Tipo de Conta / Categoria <span className="text-red-500">*</span>
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { id: 'base', label: 'Base', desc: 'Padrão' },
                    { id: 'verificado', label: 'Verificado', desc: 'Selo Oficial' },
                    { id: 'empresa', label: 'Empresa', desc: 'Comercial' }
                  ].map((t) => (
                    <button
                      key={t.id}
                      type="button"
                      onClick={() => setTier(t.id as any)}
                      className={`p-2.5 rounded-xl border text-center transition-all cursor-pointer flex flex-col items-center justify-center ${
                        tier === t.id
                          ? 'bg-indigo-600 text-white border-indigo-600 shadow-md ring-2 ring-indigo-300'
                          : 'bg-gray-50 text-gray-700 border-gray-200 hover:bg-gray-100'
                      }`}
                    >
                      <span className="text-xs font-bold block">{t.label}</span>
                      <span className={`text-[9px] font-semibold mt-0.5 ${tier === t.id ? 'text-indigo-100' : 'text-gray-400'}`}>
                        {t.desc}
                      </span>
                    </button>
                  ))}
                </div>
              </div>

              <button
                type="button"
                onClick={handleNextStep2}
                className="w-full mt-4 py-3.5 px-4 bg-indigo-500 hover:bg-indigo-600 text-white rounded-2xl font-bold text-sm shadow-md shadow-indigo-500/20 active:scale-95 transition-all cursor-pointer"
              >
                Avançar
              </button>
            </div>
          )}

          {/* STEP 3: Credenciais de Acesso */}
          {step === 3 && (
            <form onSubmit={handleSubmitRegister} className="space-y-4">
              <div className="text-center mb-4">
                <h3 className="font-bold text-gray-900 text-lg">Passo 3 — Credenciais</h3>
                <p className="text-xs text-gray-600">Crie a sua chave de acesso</p>
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Número de Contacto <span className="text-red-500">*</span>
                </label>
                <input
                  type="tel"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value.replace(/\D/g, ''))}
                  placeholder="Ex: 923456789"
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                  required
                />
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Confirmar Contacto <span className="text-red-500">*</span>
                </label>
                <input
                  type="tel"
                  value={confirmPhone}
                  onChange={(e) => setConfirmPhone(e.target.value.replace(/\D/g, ''))}
                  placeholder="Repita o número de contacto"
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50"
                  required
                />
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Criar PIN de Acesso (6 Dígitos) <span className="text-red-500">*</span>
                </label>
                <input
                  type="password"
                  maxLength={6}
                  value={pin}
                  onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
                  placeholder="••••••"
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50 tracking-widest text-center"
                  required
                />
              </div>

              <div>
                <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                  Confirmar PIN <span className="text-red-500">*</span>
                </label>
                <input
                  type="password"
                  maxLength={6}
                  value={confirmPin}
                  onChange={(e) => setConfirmPin(e.target.value.replace(/\D/g, ''))}
                  placeholder="••••••"
                  className="w-full px-4 py-3 rounded-xl border border-gray-200 text-sm font-medium focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 outline-hidden bg-gray-50/50 tracking-widest text-center"
                  required
                />
              </div>

              <button
                type="submit"
                disabled={isLoading}
                className="w-full mt-4 py-3.5 px-4 bg-indigo-500 hover:bg-indigo-600 text-white rounded-2xl font-bold text-sm shadow-md shadow-indigo-500/20 active:scale-95 transition-all disabled:opacity-50 flex items-center justify-center gap-2"
              >
                {isLoading ? (
                  <>
                    <Loader2 className="w-5 h-5 animate-spin" />
                    <span>A criar conta...</span>
                  </>
                ) : (
                  'Criar Conta'
                )}
              </button>
            </form>
          )}
        </div>
      </main>

      {/* Footer */}
      <footer className="py-4 px-6 text-center border-t border-gray-100 bg-white/80 backdrop-blur-md flex items-center justify-between max-w-md mx-auto w-full text-xs text-gray-500">
        <button
          onClick={onNavigateLogin || (() => navigate('/login'))}
          className="hover:text-indigo-600 transition-colors font-bold cursor-pointer"
        >
          Já tem conta? Entrar
        </button>
        <span className="font-bold text-gray-600">Diik7</span>
      </footer>
    </div>
  );
};
