sed -i 's/onNavigateRegister()/navigate("\/register")/g' src/components/LoginScreen.tsx
sed -i 's/onNavigateWelcome()/navigate("\/welcome")/g' src/components/LoginScreen.tsx
sed -i 's/onNavigateRegister: () => void;/onNavigateRegister?: () => void;/g' src/components/LoginScreen.tsx
sed -i 's/onNavigateWelcome: () => void;/onNavigateWelcome?: () => void;/g' src/components/LoginScreen.tsx
sed -i '22s/}) => {/}) => {\n  const navigate = useNavigate();/' src/components/LoginScreen.tsx
