import React from 'react';
import { PostCard, PostCardProps } from './PostCard';

export type MercadoPostCardProps = PostCardProps;

export const MercadoPostCard: React.FC<MercadoPostCardProps> = (props) => {
  return <PostCard {...props} />;
};

export default MercadoPostCard;
