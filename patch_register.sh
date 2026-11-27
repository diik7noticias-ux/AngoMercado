sed -i 's/onNavigateLogin()/navigate("\/login")/g' src/components/RegisterScreen.tsx
sed -i 's/onNavigateWelcome()/navigate("\/welcome")/g' src/components/RegisterScreen.tsx
sed -i 's/onNavigateLogin: () => void;/onNavigateLogin?: () => void;/g' src/components/RegisterScreen.tsx
sed -i 's/onNavigateWelcome: () => void;/onNavigateWelcome?: () => void;/g' src/components/RegisterScreen.tsx
sed -i '21s/}) => {/}) => {\n  const navigate = useNavigate();/' src/components/RegisterScreen.tsx
