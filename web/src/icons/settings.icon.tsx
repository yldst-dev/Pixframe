import { IoSettingsOutline } from 'react-icons/io5';

interface SettingsIconProps {
  size?: number;
}

const SettingsIcon = ({ size }: SettingsIconProps) => {
  return <IoSettingsOutline size={size} />;
};

export default SettingsIcon;
